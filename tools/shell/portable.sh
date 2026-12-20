#!/usr/bin/env bash
# Minecraft Puzzle
# Copyright (C) 2026 OMS Work!
#
# Licensed under the Apache License, Version 2.0 (the "License");
# you may not use this file except in compliance with the License.
# You may obtain a copy of the License at
#
#     http://www.apache.org/licenses/LICENSE-2.0
#
# Unless required by applicable law or agreed to in writing, software
# distributed under the License is distributed on an "AS IS" BASIS,
# WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
# See the License for the specific language governing permissions and
# limitations under the License.
#
# WIP / experimental: this project is incomplete; do not use for daily play.
# 平台适配层，供脚本 source 使用：`. tools/shell/portable.sh`
#
# 目标：让 build.sh / puzzle / check.sh / pdt 在 macOS、Linux 与
#       Windows（Git Bash / MSYS2 / Cygwin）上共用同一份逻辑。
#
# 提供：
#   PUZZLE_OS            macos | linux | windows | unknown
#   PUZZLE_PATH_SEP      classpath 分隔符（Windows 为 ';'，其余为 ':'）
#   puzzle_posix_path    Windows 原生路径 → POSIX 路径
#   puzzle_native_path   POSIX 路径 → 本机原生路径（Windows 上走 cygpath）
#   puzzle_path_list     POSIX 路径列表（':' 分隔）→ 本机可用的 classpath
#   puzzle_jdk_tool      JDK home + 工具名 → 可执行文件（自动补 .exe）
#   puzzle_find_jdk      找 >= 指定主版本的最高 JDK，输出其 home
#   puzzle_require_jdk   同上，找不到时打印诊断并返回 1
#   puzzle_default_meta  启动器 meta 目录的默认位置
#   puzzle_python        可用的 Python 3 解释器命令
#
# 约定：脚本内部一律使用 POSIX 路径与 ':' 分隔的 classpath 列表，
#       只在真正交给 java / javac 的参数上调用 puzzle_path_list / puzzle_native_path。
#
# 可用环境变量覆盖：
#   PUZZLE_OS、PUZZLE_JAVA_HOME、JAVA_HOME、PUZZLE_JDK_ROOTS、PUZZLE_META、PUZZLE_PYTHON

puzzle_detect_os() {
    case "$(uname -s 2>/dev/null || echo unknown)" in
        Darwin) printf 'macos' ;;
        Linux) printf 'linux' ;;
        MINGW* | MSYS* | CYGWIN*) printf 'windows' ;;
        *) printf 'unknown' ;;
    esac
}

PUZZLE_OS="${PUZZLE_OS:-$(puzzle_detect_os)}"

case "$PUZZLE_OS" in
    windows) PUZZLE_PATH_SEP=';' ;;
    *) PUZZLE_PATH_SEP=':' ;;
esac

# Windows 原生路径（C:\...）→ POSIX 路径（/c/...）
puzzle_posix_path() {
    case "${1:-}" in
        [A-Za-z]:[\\/]*)
            if command -v cygpath >/dev/null 2>&1; then
                cygpath -u "$1"
            else
                printf '%s' "$1"
            fi
            ;;
        *) printf '%s' "${1:-}" ;;
    esac
}

# POSIX 路径 → 本机原生路径（Windows 上为 D:/... 形式；其他平台原样返回）。
# Windows 故意用正斜杠：java/javac 完全接受，且写进 @argfile 时不需要反斜杠转义。
puzzle_native_path() {
    if [ "$PUZZLE_OS" = windows ] && command -v cygpath >/dev/null 2>&1; then
        cygpath -m "${1:-}"
    else
        printf '%s' "${1:-}"
    fi
}

# POSIX classpath 列表（':' 分隔）→ 本机 classpath（Windows 为 ';' 分隔 + 正斜杠路径）
# 注意：cygpath -p 一次性接收整串 classpath 时，长 classpath（>~32KB）会触发其内部
# 缓冲区上限并返回 error -1；这里逐条目转换，每条 argv 都很短，绕开该限制。
puzzle_path_list() {
    if [ "$PUZZLE_OS" = windows ] && command -v cygpath >/dev/null 2>&1; then
        local _oldifs="$IFS" _entry _win _list=""
        IFS=':'
        for _entry in ${1:-}; do
            [ -n "$_entry" ] || continue
            _win="$(cygpath -m "$_entry")"
            _list="${_list:+$_list;}$_win"
        done
        IFS="$_oldifs"
        printf '%s' "$_list"
    else
        printf '%s' "${1:-}"
    fi
}

# JDK home + 工具名 → 可执行文件路径；兼容 Windows 的 .exe 后缀
puzzle_jdk_tool() {
    _home="${1:-}"
    _tool="${2:-}"
    [ -n "$_home" ] && [ -n "$_tool" ] || return 1
    for _cand in "$_home/bin/$_tool" "$_home/bin/$_tool.exe"; do
        if [ -x "$_cand" ]; then
            printf '%s' "$_cand"
            return 0
        fi
    done
    return 1
}

# 读 JDK 主版本号（优先 release 文件，避免每次拉起 JVM）
puzzle_jdk_major() {
    _home="${1:-}"
    _major=''
    if [ -f "$_home/release" ]; then
        _major="$(sed -n 's/^JAVA_VERSION="\([0-9][0-9]*\).*/\1/p' "$_home/release" 2>/dev/null | head -1)"
    fi
    if [ -z "$_major" ]; then
        if _java="$(puzzle_jdk_tool "$_home" java)"; then
            _major="$("$_java" -version 2>&1 | sed -n 's/.*version "\([0-9][0-9]*\).*/\1/p' | head -1)"
        fi
    fi
    printf '%s' "${_major:-0}"
}

# 展开一个根目录，输出其中所有 JDK home（最多下探三层，覆盖 macOS 的 *.jdk/Contents/Home）
puzzle_expand_jdk_root() {
    _root="${1:-}"
    [ -n "$_root" ] || return 0
    for _p in "$_root" "$_root"/* "$_root"/*/* "$_root"/*/*/*; do
        if [ -d "$_p" ] && { [ -x "$_p/bin/java" ] || [ -x "$_p/bin/java.exe" ]; }; then
            printf '%s\n' "$_p"
        fi
    done
}

# 枚举候选 JDK home（POSIX 路径，每行一个）
puzzle_jdk_candidates() {
    if [ -n "${PUZZLE_JAVA_HOME:-}" ]; then
        printf '%s\n' "$(puzzle_posix_path "$PUZZLE_JAVA_HOME")"
    fi
    if [ -n "${JAVA_HOME:-}" ]; then
        printf '%s\n' "$(puzzle_posix_path "$JAVA_HOME")"
    fi

    # 候选根用 ':' 分隔（安装路径可能含空格，不能按空格拆）
    _roots=''
    case "$PUZZLE_OS" in
        macos)
            _roots="/Library/Java/JavaVirtualMachines:$HOME/Library/Java/JavaVirtualMachines"
            ;;
        linux)
            _roots="/usr/lib/jvm:/opt/java:/opt/jdk:/usr/local/java:$HOME/.jdks"
            ;;
        windows)
            _roots="/c/Program Files/Java:/c/Program Files/Eclipse Adoptium:/c/Program Files/Microsoft"
            _roots="$_roots:/c/Program Files/Zulu:/c/Program Files/BellSoft:/c/Program Files/Amazon Corretto"
            _roots="$_roots:/c/Program Files/Android/Android Studio/jbr:$HOME/.jdks:$HOME/scoop/apps"
            ;;
    esac

    # PUZZLE_JDK_ROOTS 用 ':' 分隔，指向自定义安装根目录（POSIX 路径，如 /d/dev/Runtime/Lang/Java）
    if [ -n "${PUZZLE_JDK_ROOTS:-}" ]; then
        _roots="$_roots:$PUZZLE_JDK_ROOTS"
    fi

    _rest="$_roots"
    while [ -n "$_rest" ]; do
        case "$_rest" in
            *:*) _one="${_rest%%:*}"; _rest="${_rest#*:}" ;;
            *) _one="$_rest"; _rest='' ;;
        esac
        [ -n "$_one" ] || continue
        _one="$(puzzle_posix_path "$_one")"
        [ -d "$_one" ] || continue
        puzzle_expand_jdk_root "$_one"
    done
}

# 找 >= want 的 JDK，输出 home；找不到输出空。
# PUZZLE_JAVA_HOME / JAVA_HOME 是显式指定，满足版本要求时优先返回；
# 第二个参数 prefer_exact=1 时优先返回主版本恰好等于 want 的 JDK，没有精确匹配再退回最高版本。
puzzle_find_jdk() {
    _want="${1:-21}"
    _prefer_exact="${2:-0}"
    _best=''
    _best_major=0
    _exact=''

    for _pin in "${PUZZLE_JAVA_HOME:-}" "${JAVA_HOME:-}"; do
        [ -n "$_pin" ] || continue
        _pin_home="$(puzzle_posix_path "$_pin")"
        [ -d "$_pin_home" ] || continue
        _pin_major="$(puzzle_jdk_major "$_pin_home")"
        case "$_pin_major" in '' | *[!0-9]*) continue ;; esac
        if [ "$_pin_major" -ge "$_want" ]; then
            printf '%s' "$_pin_home"
            return 0
        fi
    done

    _cands=()
    while IFS= read -r _line; do
        [ -n "$_line" ] && _cands+=("$_line")
    done <<EOF
$(puzzle_jdk_candidates)
EOF

    for _home in "${_cands[@]}"; do
        [ -d "$_home" ] || continue
        _major="$(puzzle_jdk_major "$_home")"
        case "$_major" in '' | *[!0-9]*) continue ;; esac
        [ "$_major" -ge "$_want" ] || continue
        if [ "$_major" -eq "$_want" ] && [ -z "$_exact" ]; then
            _exact="$_home"
        fi
        if [ "$_major" -gt "$_best_major" ]; then
            _best_major="$_major"
            _best="$_home"
        fi
    done

    if [ "$_prefer_exact" = 1 ] && [ -n "$_exact" ]; then
        _best="$_exact"
    fi
    [ -n "$_best" ] && printf '%s' "$_best"
    return 0
}

# 同 puzzle_find_jdk，但找不到时打印可执行的诊断
puzzle_require_jdk() {
    _want="${1:-21}"
    _home="$(puzzle_find_jdk "$_want" "${2:-0}")"
    if [ -z "$_home" ]; then
        {
            echo "[puzzle] 找不到 JDK ${_want}+（当前平台：${PUZZLE_OS}）"
            echo "[puzzle] 请任选一种方式指定："
            echo "         JAVA_HOME=/path/to/jdk-21 ./build.sh"
            echo "         PUZZLE_JAVA_HOME=/path/to/jdk-21 ./build.sh"
            echo "         PUZZLE_JDK_ROOTS=/path/to/jdk-root ./build.sh"
        } >&2
        return 1
    fi
    printf '%s' "$_home"
}

# 启动器 meta 目录的默认位置（PUZZLE_META 优先，由调用方处理）
puzzle_default_meta() {
    case "$PUZZLE_OS" in
        macos) printf '%s' "$HOME/Library/Application Support/ModrinthApp/meta" ;;
        windows)
            _appdata="$(puzzle_posix_path "${APPDATA:-$HOME/AppData/Roaming}")"
            printf '%s' "$_appdata/ModrinthApp/meta"
            ;;
        linux) printf '%s' "$HOME/.local/share/ModrinthApp/meta" ;;
        *) printf '%s' "$HOME/.minecraft" ;;
    esac
}

# 可用的 Python 3（输出命令，可能含空格，如 "py -3"）
puzzle_python() {
    if [ -n "${PUZZLE_PYTHON:-}" ]; then
        printf '%s' "$PUZZLE_PYTHON"
        return 0
    fi
    for _cand in python3 python "py -3"; do
        # 不加引号是有意的：允许 "py -3" 这类带参数的命令
        if $_cand -c 'import sys; sys.exit(0 if sys.version_info[0] == 3 else 1)' >/dev/null 2>&1; then
            printf '%s' "$_cand"
            return 0
        fi
    done
    return 1
}
