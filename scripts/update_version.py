#!/usr/bin/env python3
"""嘴替（mouthpiece）版本号与产物文档同步器（纯标准库）。

用途
====
把一次发版需要同步的版本号一次性写全，避免漏改文档：

  * android-project/app/build.gradle.kts        versionCode / versionName
  * AppInfo.kt                                  versionLabel / buildNumber / versionWithBuild
  * README.md                                   当前状态行、安装包下载链接、构建产物表头、包信息行
  * docs/01-架构与模块.md                         AppInfo 行
  * docs/05-功能规则清单.md                       「关于」行
  * android-project/README.md                   包信息行

构建完成后，再由发版脚本调用 --backfill-apk 把 README「当前构建产物」表的体积 / SHA-256
以及顶部下载链接的体积回填成真实构建值。

用法
====
  python scripts/update_version.py --version 0.1.7
  python scripts/update_version.py --version 0.1.7 --dry-run
  python scripts/update_version.py --print-current                 # 输出「0.1.6 6」
  python scripts/update_version.py --backfill-apk path/to/app-release.apk
  python scripts/update_version.py --backfill-apk ... --dry-run

约定
====
  * versionCode 自动 = build.gradle.kts 当前 versionCode + 1；
  * 幂等：目标版本等于当前版本时不再自增 versionCode，重复执行不会产生新改动；
  * 只改目标行（逐行正则全匹配），其余内容一字不动；
  * 原文件是 UTF-8 无 BOM 就保持无 BOM，有 BOM 则保留 BOM；换行符（LF/CRLF）原样保留；
  * --dry-run 只打印计划，不写任何文件。
"""

from __future__ import annotations

import argparse
import hashlib
import re
import sys
from dataclasses import dataclass, field
from pathlib import Path

SCRIPT_DIR = Path(__file__).resolve().parent
DEFAULT_ROOT = SCRIPT_DIR.parent

GRADLE_REL = "android-project/app/build.gradle.kts"
APP_INFO_REL = "android-project/app/src/main/java/com/mouthpiece/app/AppInfo.kt"
README_REL = "README.md"
DOCS_01_REL = "docs/01-架构与模块.md"
DOCS_05_REL = "docs/05-功能规则清单.md"
ANDROID_README_REL = "android-project/README.md"

SEMVER_PATTERN = re.compile(r"^(0|[1-9][0-9]*)\.(0|[1-9][0-9]*)\.(0|[1-9][0-9]*)$")
EOL_PATTERN = re.compile(r"^(.*?)(\r\n|\n|\r)?$", re.DOTALL)

EXAMPLES = """\
示例：
  python scripts/update_version.py --version 0.1.7
  python scripts/update_version.py --version 0.1.7 --dry-run
  python scripts/update_version.py --print-current
  python scripts/update_version.py --backfill-apk android-project/app/build/outputs/apk/release/app-release.apk
"""


class UpdateError(RuntimeError):
    """可预期的失败（格式不符、文件结构变化、找不到目标行等），统一转成易读的错误信息。"""


# ---------------------------------------------------------------------------
# 基础 IO：保留 BOM / 换行符
# ---------------------------------------------------------------------------


def read_text(path: Path) -> tuple[str, bool]:
    """读取 UTF-8 文本，返回 (去 BOM 的文本, 原本是否带 BOM)。"""
    try:
        data = path.read_bytes()
    except FileNotFoundError as exc:
        raise UpdateError(f"文件不存在：{path}（请确认在仓库根目录执行，或用 --root 指定仓库根）") from exc
    except OSError as exc:
        raise UpdateError(f"读取文件失败：{path}（{exc}）") from exc

    has_bom = data.startswith(b"\xef\xbb\xbf")
    try:
        text = data.decode("utf-8-sig")
    except UnicodeDecodeError as exc:
        raise UpdateError(f"{path} 不是合法 UTF-8 文本：{exc}") from exc
    return text, has_bom


def write_text(path: Path, text: str, has_bom: bool) -> None:
    data = text.encode("utf-8")
    if has_bom:
        data = b"\xef\xbb\xbf" + data
    try:
        path.write_bytes(data)
    except OSError as exc:
        raise UpdateError(f"写入文件失败：{path}（{exc}）") from exc


def split_eol(line: str) -> tuple[str, str]:
    """把一行拆成 (行内容, 行尾换行符)，行尾可能为空（文件最后一行）。"""
    matched = EOL_PATTERN.match(line)
    if matched is None:  # pragma: no cover - EOL_PATTERN 能匹配任意字符串
        return line, ""
    return matched.group(1), matched.group(2) or ""


# ---------------------------------------------------------------------------
# 版本号
# ---------------------------------------------------------------------------


def parse_semver(value: str) -> tuple[int, int, int]:
    matched = SEMVER_PATTERN.match(value.strip())
    if matched is None:
        raise UpdateError(f"版本号格式不合法：{value!r}（要求 X.Y.Z，每段为不以 0 开头的非负整数，例如 0.1.7）")
    return tuple(int(part) for part in matched.groups())  # type: ignore[return-value]


def render_semver(version: tuple[int, int, int]) -> str:
    return ".".join(str(part) for part in version)


def read_current_version(root: Path) -> tuple[str, int]:
    """从 build.gradle.kts 读取当前 versionName / versionCode。"""
    path = root / GRADLE_REL
    text, _ = read_text(path)

    names: list[str] = []
    codes: list[int] = []
    for line in text.splitlines():
        name_match = re.fullmatch(r'\s*versionName\s*=\s*"([^"]*)"\s*', line)
        if name_match is not None:
            names.append(name_match.group(1))
        code_match = re.fullmatch(r"\s*versionCode\s*=\s*(\d+)\s*", line)
        if code_match is not None:
            codes.append(int(code_match.group(1)))

    if len(names) != 1 or len(codes) != 1:
        raise UpdateError(
            f"{GRADLE_REL} 中 versionName / versionCode 应各出现一次，实际分别匹配到 "
            f"{len(names)} / {len(codes)} 次；请检查 android.defaultConfig 是否被改动。"
        )
    return names[0], codes[0]


# ---------------------------------------------------------------------------
# 行规则引擎
# ---------------------------------------------------------------------------


@dataclass(frozen=True)
class Change:
    label: str
    lineno: int
    old: str
    new: str


@dataclass(frozen=True)
class LineRule:
    """一条「必须且只能命中一行」的行级替换规则。"""

    label: str
    pattern: re.Pattern[str]
    rebuild: "callable"  # type: ignore[valid-type]

    def apply(self, text: str, rel_path: str) -> tuple[str, list[Change]]:
        out_lines: list[str] = []
        changes: list[Change] = []
        matched = 0

        for lineno, raw_line in enumerate(text.splitlines(keepends=True), start=1):
            body, eol = split_eol(raw_line)
            matched_line = self.pattern.fullmatch(body)
            if matched_line is None:
                out_lines.append(raw_line)
                continue
            matched += 1
            new_body = self.rebuild(matched_line)
            if new_body != body:
                changes.append(Change(self.label, lineno, body, new_body))
            out_lines.append(new_body + eol)

        if matched != 1:
            raise UpdateError(
                f"{rel_path}：未找到唯一的「{self.label}」行（匹配到 {matched} 行）。"
                " 目标文件的格式可能已变化，请手工检查该行并同步修改 scripts/update_version.py 中的正则。"
            )
        return "".join(out_lines), changes


@dataclass(frozen=True)
class FileSpec:
    rel_path: str
    rules: tuple[LineRule, ...]


@dataclass
class FilePlan:
    rel_path: str
    path: Path
    has_bom: bool
    original: str
    updated: str
    changes: list[Change] = field(default_factory=list)

    @property
    def changed(self) -> bool:
        return self.updated != self.original


def plan_file(root: Path, spec: FileSpec) -> FilePlan:
    """在内存中算出某个文件的全部改动；任何规则不命中都会抛错（因此不会出现半套写入）。"""
    path = root / spec.rel_path
    text, has_bom = read_text(path)
    updated = text
    changes: list[Change] = []
    for rule in spec.rules:
        updated, rule_changes = rule.apply(updated, spec.rel_path)
        changes.extend(rule_changes)
    return FilePlan(spec.rel_path, path, has_bom, text, updated, changes)


# ---------------------------------------------------------------------------
# 版本升级：规则定义
# ---------------------------------------------------------------------------


def build_version_specs(new_version: str, new_code: int) -> list[FileSpec]:
    code_text = str(new_code)

    def code_rebuild(match: "re.Match[str]") -> str:
        return match.group(1) + code_text + match.group(3)

    def version_rebuild(match: "re.Match[str]") -> str:
        return match.group(1) + new_version + match.group(3)

    return [
        FileSpec(
            GRADLE_REL,
            rules=(
                LineRule(
                    "versionCode",
                    re.compile(r"^(\s*versionCode\s*=\s*)(\d+)(\s*(?://.*)?)$"),
                    code_rebuild,
                ),
                LineRule(
                    "versionName",
                    re.compile(r'^(\s*versionName\s*=\s*")([^"]*)(")(\s*(?://.*)?)$'),
                    lambda m: m.group(1) + new_version + m.group(3) + m.group(4),
                ),
            ),
        ),
        FileSpec(
            APP_INFO_REL,
            rules=(
                LineRule(
                    "versionLabel",
                    re.compile(r'^(\s*val versionLabel: String get\(\) = ".*?v)(\d+\.\d+\.\d+)(".*)$'),
                    version_rebuild,
                ),
                LineRule(
                    "buildNumber",
                    re.compile(r"^(\s*val buildNumber: Int get\(\) = )(\d+)(\s*(?://.*)?)$"),
                    code_rebuild,
                ),
                LineRule(
                    "versionWithBuild",
                    re.compile(r'^(\s*val versionWithBuild: String get\(\) = "v)(\d+\.\d+\.\d+)( \(.*)$'),
                    lambda m: m.group(1) + new_version + m.group(3),
                ),
            ),
        ),
        FileSpec(
            README_REL,
            rules=(
                LineRule(
                    "README 当前状态行",
                    re.compile(r"^(\*\*当前状态\*\*：v)(\d+\.\d+\.\d+)(（versionCode )(\d+)(）.*)$"),
                    lambda m: m.group(1) + new_version + m.group(3) + code_text + m.group(5),
                ),
                LineRule(
                    "README 安装包下载链接版本",
                    re.compile(r"^(.*?\[Releases · v)(\d+\.\d+\.\d+)(\].*)$"),
                    version_rebuild,
                ),
                LineRule(
                    "README 构建产物表头版本",
                    re.compile(r"^(\| 产物 \| 体积 \| SHA-256（本次本地构建，v)(\d+\.\d+\.\d+)(）.*)$"),
                    version_rebuild,
                ),
                LineRule(
                    "README 包信息版本",
                    re.compile(r"^(包信息经 .*?versionCode )(\d+)(、versionName )(\d+\.\d+\.\d+)(、.*)$"),
                    lambda m: m.group(1) + code_text + m.group(3) + new_version + m.group(5),
                ),
            ),
        ),
        FileSpec(
            DOCS_01_REL,
            rules=(
                LineRule(
                    "docs/01 AppInfo 行",
                    re.compile(
                        r'^(\| `AppInfo` \| 版本常量：.*?versionLabel = "内测版 v)'
                        r'(\d+\.\d+\.\d+)("`、`buildNumber = )(\d+)(`.*)$'
                    ),
                    lambda m: m.group(1) + new_version + m.group(3) + code_text + m.group(5),
                ),
            ),
        ),
        FileSpec(
            DOCS_05_REL,
            rules=(
                LineRule(
                    "docs/05 关于行",
                    re.compile(r"^(\| 关于 \| 版本号 `内测版 v)(\d+\.\d+\.\d+)(`、构建号 )(\d+)(、.*)$"),
                    lambda m: m.group(1) + new_version + m.group(3) + code_text + m.group(5),
                ),
            ),
        ),
        FileSpec(
            ANDROID_README_REL,
            rules=(
                LineRule(
                    "android-project/README 包信息行",
                    re.compile(
                        r"^(\| 包信息 \| `aapt2 dump badging` \| .*?"
                        r"versionName / versionCode 按发版需要升到 `)(\d+\.\d+\.\d+)(` / `)(\d+)(`.*)$"
                    ),
                    lambda m: m.group(1) + new_version + m.group(3) + code_text + m.group(5),
                ),
            ),
        ),
    ]


# ---------------------------------------------------------------------------
# 构建产物回填：规则定义
# ---------------------------------------------------------------------------


def build_backfill_specs(size_mb: str, sha256_hex: str) -> list[FileSpec]:
    return [
        FileSpec(
            README_REL,
            rules=(
                LineRule(
                    "README 产物表 app-release.apk 行（体积 + SHA-256）",
                    re.compile(
                        r"^(\| `app-release\.apk`[^|]*\|\s*)([0-9]+(?:\.[0-9]+)?)( MB\s*\|\s*`)"
                        r"([0-9A-Fa-f]{64})(`\s*\|.*)$"
                    ),
                    lambda m: m.group(1) + size_mb + m.group(3) + sha256_hex + m.group(5),
                ),
                LineRule(
                    "README 安装包下载链接体积",
                    re.compile(r"^(.*?安装包下载.*?约\s*)([0-9]+(?:\.[0-9]+)?)(\s*MB.*)$"),
                    lambda m: m.group(1) + size_mb + m.group(3),
                ),
            ),
        ),
    ]


# ---------------------------------------------------------------------------
# 输出
# ---------------------------------------------------------------------------


def brief(text: str, limit: int = 110) -> str:
    text = text.strip()
    if len(text) <= limit:
        return text
    return text[: limit - 1] + "…"


def print_plan(plans: list[FilePlan], dry_run: bool) -> None:
    if dry_run:
        print("[dry-run] 以下修改不会写入磁盘：")
    changed_plans = [plan for plan in plans if plan.changed]
    if not changed_plans:
        print("  （无变化：所有目标行已是期望值）")
        return
    for plan in changed_plans:
        print(f"  {plan.rel_path}")
        for change in plan.changes:
            print(f"    L{change.lineno} · {change.label}")
            print(f"      - {brief(change.old)}")
            print(f"      + {brief(change.new)}")


def write_plans(plans: list[FilePlan]) -> int:
    """写入所有有变化的文件；返回改动行数合计。"""
    total = 0
    for plan in plans:
        if not plan.changed:
            continue
        write_text(plan.path, plan.updated, plan.has_bom)
        total += len(plan.changes)
        print(f"  ✓ {plan.rel_path}（{len(plan.changes)} 处）")
    return total


# ---------------------------------------------------------------------------
# 各模式
# ---------------------------------------------------------------------------


def cmd_version(args: argparse.Namespace, root: Path) -> int:
    current_version, current_code = read_current_version(root)
    current_tuple = parse_semver(current_version)
    target_tuple = parse_semver(args.version)
    target_version = render_semver(target_tuple)

    if target_tuple < current_tuple:
        raise UpdateError(
            f"目标版本 {target_version} 小于当前版本 {current_version}；"
            "发版只能递增版本号，若要回退版本请手工修改 build.gradle.kts。"
        )

    if target_tuple == current_tuple:
        new_code = current_code
        code_note = f"versionCode {current_code}（目标版本与当前一致，幂等模式，不再自增）"
    else:
        new_code = current_code + 1
        code_note = f"versionCode {new_code}（{current_code} + 1）"

    # AppInfo.buildNumber 与 build.gradle.kts 不一致时只提示、不中止（本次会统一为 new_code）
    app_info_text, _ = read_text(root / APP_INFO_REL)
    build_number = None
    for line in app_info_text.splitlines():
        matched = re.fullmatch(r"\s*val buildNumber: Int get\(\) = (\d+)\s*", line)
        if matched is not None:
            build_number = int(matched.group(1))
    if build_number is not None and build_number != current_code:
        print(
            f"提示：AppInfo.buildNumber 当前为 {build_number}，与 build.gradle.kts 的 "
            f"versionCode {current_code} 不一致；本次会统一为 {new_code}。"
        )

    print(f"当前版本：{current_version}（versionCode {current_code}）")
    print(f"目标版本：{target_version}（{code_note}）")

    specs = build_version_specs(target_version, new_code)
    plans = [plan_file(root, spec) for spec in specs]
    total_changes = sum(len(plan.changes) for plan in plans)

    if args.dry_run:
        print_plan(plans, dry_run=True)
        print(f"[dry-run] 完成：计划修改 {len(plans)} 个文件、{total_changes} 处版本引用。")
        return 0

    if total_changes == 0:
        print("所有版本引用已是最新，无需修改（幂等）。")
        return 0

    print(f"更新 {len([plan for plan in plans if plan.changed])} 个文件：")
    written = write_plans(plans)
    print(f"完成：共更新 {written} 处版本引用。")
    return 0


def cmd_print_current(root: Path) -> int:
    version, code = read_current_version(root)
    parse_semver(version)  # 保证是合法 X.Y.Z，避免 release.sh 拿到脏数据
    print(f"{version} {code}")
    return 0


def cmd_backfill(args: argparse.Namespace, root: Path) -> int:
    apk_path = Path(args.backfill_apk).expanduser()
    if not apk_path.is_file():
        raise UpdateError(f"APK 不存在：{apk_path}（请先构建 release 包）")
    try:
        data = apk_path.read_bytes()
    except OSError as exc:
        raise UpdateError(f"读取 APK 失败：{apk_path}（{exc}）") from exc

    size_bytes = len(data)
    size_mb = f"{size_bytes / 1048576:.2f}"
    sha256_hex = hashlib.sha256(data).hexdigest().upper()

    print(f"APK：{apk_path}")
    print(f"体积：{size_bytes} 字节（{size_mb} MB）")
    print(f"SHA-256：{sha256_hex}")

    specs = build_backfill_specs(size_mb, sha256_hex)
    plans = [plan_file(root, spec) for spec in specs]
    total_changes = sum(len(plan.changes) for plan in plans)

    if args.dry_run:
        print_plan(plans, dry_run=True)
        print(f"[dry-run] 完成：计划回填 {total_changes} 处产物信息。")
        return 0

    if total_changes == 0:
        print("README 产物表已是该 APK 的体积 / SHA-256，无需修改（幂等）。")
        return 0

    print("回填 README：")
    written = write_plans(plans)
    print(f"完成：共回填 {written} 处产物信息。")
    return 0


# ---------------------------------------------------------------------------
# CLI
# ---------------------------------------------------------------------------


def build_parser() -> argparse.ArgumentParser:
    parser = argparse.ArgumentParser(
        description="嘴替（mouthpiece）版本号 / 产物文档同步器",
        formatter_class=argparse.RawDescriptionHelpFormatter,
        epilog=EXAMPLES,
    )
    parser.add_argument("--version", metavar="X.Y.Z", help="升级到该版本号；versionCode 自动 = 当前值 + 1")
    parser.add_argument("--dry-run", action="store_true", help="只打印计划，不写任何文件")
    parser.add_argument("--root", metavar="DIR", default=str(DEFAULT_ROOT), help="仓库根目录（默认本脚本的上一级）")
    parser.add_argument("--print-current", action="store_true", help="打印当前版本（形如：0.1.6 6）后退出")
    parser.add_argument("--backfill-apk", metavar="APK", help="构建后回填 README 产物表（体积 / SHA-256）")
    return parser


def configure_stdio() -> None:
    """统一 UTF-8 输出，避免 Windows 控制台 / Git Bash 管道编码不一致导致中文乱码。"""
    for stream in (sys.stdout, sys.stderr):
        try:
            stream.reconfigure(encoding="utf-8", errors="replace")  # type: ignore[attr-defined]
        except (AttributeError, ValueError):  # pragma: no cover - 非 TextIOWrapper 时忽略
            pass


def main(argv: list[str] | None = None) -> int:
    configure_stdio()
    parser = build_parser()
    args = parser.parse_args(argv)

    modes = [bool(args.version), args.print_current, bool(args.backfill_apk)]
    if sum(modes) != 1:
        parser.error("必须且只能指定一种模式：--version X.Y.Z、--print-current、--backfill-apk APK")
    if args.version is not None:
        try:
            parse_semver(args.version)  # 尽早给出格式错误（属于命令行用法错误，退出码 2）
        except UpdateError as exc:
            parser.error(str(exc))
    if args.version is not None and args.backfill_apk:  # pragma: no cover - 上面的校验已覆盖
        parser.error("--version 与 --backfill-apk 不能同时使用")

    root = Path(args.root).expanduser().resolve()
    if not (root / GRADLE_REL).is_file():
        print(
            f"错误：{root} 看起来不是仓库根目录（找不到 {GRADLE_REL}）。"
            " 请在仓库根目录执行，或用 --root 指定仓库根。",
            file=sys.stderr,
        )
        return 1

    try:
        if args.print_current:
            return cmd_print_current(root)
        if args.backfill_apk:
            return cmd_backfill(args, root)
        return cmd_version(args, root)
    except UpdateError as exc:
        print(f"错误：{exc}", file=sys.stderr)
        return 1


if __name__ == "__main__":
    raise SystemExit(main())
