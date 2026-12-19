/*
 * Minecraft Puzzle
 * Copyright (C) 2026 OMS Work!
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU Affero General Public License for more details.
 *
 * You should have received a copy of the GNU Affero General Public License
 * along with this program.  If not, see <https://www.gnu.org/licenses/>.
 *
 *
 * Commercial license: see COMMERCIAL.md.
 * WIP / experimental: this project is incomplete; do not use for daily play.
 */
package main

import (
	"encoding/json"
	"fmt"
	"os"
	"os/exec"
	"path/filepath"
	"regexp"
	"sort"
	"strings"
)

type doctorCheck struct {
	Name   string `json:"name"`
	Status string `json:"status"` // PASS / WARN / FAIL
	Detail string `json:"detail"`
	Hint   string `json:"hint,omitempty"`
}

type doctorReport struct {
	Root     string        `json:"root"`
	Platform string        `json:"platform"`
	Checks   []doctorCheck `json:"checks"`
	Failed   int           `json:"failed"`
	Warned   int           `json:"warned"`
}

var reJavaVersion = regexp.MustCompile(`version "([^"]+)"`)

func cmdDoctor(argv []string) int {
	fs := newFlagSet("doctor")
	asJSON := fs.Bool("json", false, "print JSON report")
	if err := fs.Parse(argv); err != nil {
		return 2
	}
	rep := runDoctor()
	if *asJSON {
		jb, _ := json.MarshalIndent(rep, "", "  ")
		fmt.Println(string(jb))
	} else {
		fmt.Printf("Puzzle PDT doctor\n- root: %s\n- checks: %d (failed=%d, warned=%d)\n\n",
			rep.Root, len(rep.Checks), rep.Failed, rep.Warned)
		for _, c := range rep.Checks {
			fmt.Printf("[%s] %s: %s\n", c.Status, c.Name, c.Detail)
			if c.Hint != "" {
				fmt.Printf("       hint: %s\n", c.Hint)
			}
		}
	}
	if rep.Failed > 0 {
		return 1
	}
	return 0
}

func runDoctor() doctorReport {
	rep := doctorReport{Root: root}
	rep.Platform = osKind()
	add := func(name, status, detail, hint string) {
		rep.Checks = append(rep.Checks, doctorCheck{Name: name, Status: status, Detail: detail, Hint: hint})
		switch status {
		case "FAIL":
			rep.Failed++
		case "WARN":
			rep.Warned++
		}
	}

	// 1. Repository layout.
	var required = []string{
		"build.sh", "puzzle", "pdt", "check.sh",
		"tools/pdt-go/go.mod", "tools/pdt-go/main.go",
		"src/main/java/dev/puzzle/launch/Launch.java",
		"docs/PDT.md", "docs/HANDOVER.md",
	}
	var missing []string
	for _, f := range required {
		if !fileExists(filepath.Join(root, filepath.FromSlash(f))) {
			missing = append(missing, f)
		}
	}
	if len(missing) > 0 {
		add("repo-layout", "FAIL", "missing: "+strings.Join(missing, ", "), "run pdt from the Puzzle repository root or set PDT_ROOT")
	} else {
		add("repo-layout", "PASS", fmt.Sprintf("%d required entry files present", len(required)), "")
	}

	// 2. Go toolchain.
	if goBin, err := exec.LookPath("go"); err == nil {
		out, err := exec.Command(goBin, "version").CombinedOutput()
		if err == nil {
			detail := strings.TrimSpace(string(out)) + " (" + goBin + ")"
			if _, gerr := exec.LookPath("gofmt"); gerr != nil {
				side := filepath.Join(filepath.Dir(goBin), map[bool]string{true: "gofmt.exe", false: "gofmt"}[osKind() == "windows"])
				if fileExists(side) {
					detail += "; gofmt at " + side
					add("go", "PASS", detail, "")
					goto javaCheck
				}
				add("go", "WARN", detail+"; gofmt not in PATH", "add Go bin to PATH so pdt audit can check gofmt")
				goto javaCheck
			}
			add("go", "PASS", detail, "")
		} else {
			add("go", "FAIL", fmt.Sprintf("go version failed: %v: %s", err, strings.TrimSpace(string(out))), "install Go 1.22+")
		}
	} else {
		add("go", "FAIL", "go not found in PATH", "install Go and add it to PATH (needed to build ./pdt and run pdt audit)")
	}

javaCheck:
	// 3. JDK 21.
	javaBin, javaHome := findJava21()
	if javaBin == "" {
		add("java", "FAIL", "java not found (PUZZLE_JAVA_HOME, JAVA_HOME, PATH)", "install Temurin JDK 21 and set PUZZLE_JAVA_HOME")
	} else {
		out, err := exec.Command(javaBin, "-version").CombinedOutput()
		ver := ""
		if m := reJavaVersion.FindStringSubmatch(string(out)); m != nil {
			ver = m[1]
		}
		major := strings.Split(ver, ".")[0]
		if major == "21" {
			add("java", "PASS", fmt.Sprintf("java %s (%s, home=%s)", ver, javaBin, javaHome), "")
		} else if major > "21" {
			add("java", "WARN", fmt.Sprintf("java %s (%s); build.sh targets JDK 21", ver, javaBin),
				"set PUZZLE_JAVA_HOME to a JDK 21 installation")
		} else if err != nil {
			add("java", "FAIL", fmt.Sprintf("java -version failed: %v", err), "check JAVA_HOME/PUZZLE_JAVA_HOME")
		} else {
			add("java", "FAIL", fmt.Sprintf("java %s (%s); Puzzle requires JDK 21", ver, javaBin),
				"install Temurin JDK 21 and set PUZZLE_JAVA_HOME")
		}
		if javaHome != "" {
			javac := filepath.Join(javaHome, "bin", map[bool]string{true: "javac.exe", false: "javac"}[osKind() == "windows"])
			if !fileExists(javac) {
				if jc, err := exec.LookPath("javac"); err == nil {
					javac = jc
				}
			}
			if !fileExists(javac) {
				add("javac", "FAIL", "javac not found next to java and not in PATH", "use a full JDK 21, not a JRE")
			} else {
				add("javac", "PASS", javac, "")
			}
		}
	}

	// 4. Python 3 (optional for Go PDT, required by RIR/dev scripts).
	if py := findPython(); py != "" {
		out, _ := exec.Command(py, "--version").CombinedOutput()
		add("python", "PASS", strings.TrimSpace(string(out))+" ("+py+")", "")
	} else {
		add("python", "WARN", "python3/python not found", "set PUZZLE_PYTHON; RIR and some tools/*.py scripts need Python 3")
	}

	// 5. Shell + git.
	if bashBin := findBash(); bashBin != "" {
		add("bash", "PASS", bashBin, "")
	} else {
		add("bash", "FAIL", "bash not found in PATH or next to git", "install Git Bash (Windows) or bash; build.sh/puzzle/pdt wrappers depend on it")
	}
	if gitBin, err := exec.LookPath("git"); err == nil {
		out, _ := exec.Command(gitBin, "--version").CombinedOutput()
		add("git", "PASS", strings.TrimSpace(string(out))+" ("+gitBin+")", "")
	} else {
		add("git", "WARN", "git not found in PATH", "install git for version control / commit checks")
	}

	// 6. Game / loader artifacts.
	var missingBuild []string
	for _, f := range []string{"build/puzzle.jar", "build/plus-shim.jar"} {
		if !fileExists(filepath.Join(root, filepath.FromSlash(f))) {
			missingBuild = append(missingBuild, f)
		}
	}
	if len(missingBuild) > 0 {
		add("build-artifacts", "WARN", "missing: "+strings.Join(missingBuild, ", "), "run ./build.sh")
	} else {
		add("build-artifacts", "PASS", "build/puzzle.jar and build/plus-shim.jar present", "")
	}
	mojmap := findMojmapJar()
	if mojmap == "" {
		add("mojmap-jar", "WARN", "minecraft-1.21.1-mojmap.jar not found under run-*/.puzzle or PUZZLE_META/.puzzle",
			"run ./build.sh once with PUZZLE_META/PUZZLE_VERSION_JSON set, or ./puzzle --prepare-only")
	} else {
		add("mojmap-jar", "PASS", rel(mojmap), "")
	}
	if matches, _ := filepath.Glob(filepath.Join(root, "libs", "*.jar")); len(matches) > 0 {
		add("libs", "PASS", fmt.Sprintf("%d jars in libs/", len(matches)), "")
	} else if fileExists(filepath.Join(root, "tools", "fetch_libs.py")) {
		add("libs", "WARN", "libs/*.jar is empty (fetched on demand, not tracked)", "run tools/fetch_libs.py or ./build.sh (auto-fetches missing jars)")
	} else {
		add("libs", "FAIL", "libs/*.jar is empty and tools/fetch_libs.py is missing", "restore libs/ or the fetch script (build cannot compile without ASM/Gson/Mixin)")
	}

	// 7. Modpacks / logs already on disk.
	var runs []string
	if entries, err := os.ReadDir(root); err == nil {
		for _, e := range entries {
			if e.IsDir() && strings.HasPrefix(e.Name(), "run-") {
				logPath := filepath.Join(root, e.Name(), "logs", "latest.log")
				if fileExists(logPath) {
					mods, _ := filepath.Glob(filepath.Join(root, e.Name(), "mods", "*.jar"))
					runs = append(runs, fmt.Sprintf("%s (%d mods, latest.log)", e.Name(), len(mods)))
				}
			}
		}
	}
	sort.Strings(runs)
	if len(runs) > 0 {
		add("run-dirs", "PASS", strings.Join(runs, "; "), "")
	} else {
		add("run-dirs", "WARN", "no run-*/logs/latest.log found", "run ./pdt matrix --mods <dir> --game-dir <dir> or ./puzzle to produce a log")
	}
	if logs, _ := resolveLogFiles(nil, nil); len(logs) > 0 {
		add("log-discovery", "PASS", fmt.Sprintf("%d log candidates; e.g. %s", len(logs), rel(logs[0])), "")
	} else {
		add("log-discovery", "WARN", "no logs matched auto-discovery", "pass ./pdt issues --log FILE or --dir DIR")
	}
	return rep
}

func osKind() string {
	if filepath.Separator == '\\' {
		return "windows"
	}
	return "unix"
}

// fromShellPath converts Git Bash/MSYS paths like /d/dev/... to D:/dev/... on Windows.
func fromShellPath(v string) string {
	if osKind() == "windows" && len(v) >= 3 && v[0] == '/' && v[2] == '/' &&
		((v[1] >= 'a' && v[1] <= 'z') || (v[1] >= 'A' && v[1] <= 'Z')) {
		return strings.ToUpper(v[1:2]) + ":/" + v[3:]
	}
	return v
}

// findBash locates bash on PATH or next to git (Git Bash on Windows).
func findBash() string {
	if p, err := exec.LookPath("bash"); err == nil {
		return p
	}
	if gitBin, err := exec.LookPath("git"); err == nil {
		home := filepath.Dir(filepath.Dir(gitBin))
		for _, rel := range []string{"bin/bash.exe", "bin/bash", "usr/bin/bash.exe", "usr/bin/bash"} {
			cand := filepath.Join(home, filepath.FromSlash(rel))
			if fileExists(cand) {
				return cand
			}
		}
	}
	return ""
}

func javaMajor(javaBin string) int {
	out, err := exec.Command(javaBin, "-version").CombinedOutput()
	if err != nil {
		return 0
	}
	m := reJavaVersion.FindSubmatch(out)
	if m == nil {
		return 0
	}
	ver := string(m[1])
	major := ver
	if idx := strings.IndexByte(ver, '.'); idx > 0 {
		major = ver[:idx]
	}
	n := 0
	for _, c := range major {
		if c < '0' || c > '9' {
			return 0
		}
		n = n*10 + int(c-'0')
	}
	return n
}

func javaBinIn(home string) string {
	name := "java"
	if osKind() == "windows" {
		name = "java.exe"
	}
	cand := filepath.Join(home, "bin", name)
	if fileExists(cand) {
		return cand
	}
	return ""
}

func findJava21() (bin, home string) {
	// Explicit PUZZLE_JAVA_HOME always wins so doctor reports its actual version.
	if h := fromShellPath(os.Getenv("PUZZLE_JAVA_HOME")); h != "" {
		if cand := javaBinIn(h); cand != "" {
			return cand, h
		}
		if fileExists(filepath.Join(h, "java")) {
			return filepath.Join(h, "java"), h
		}
	}
	fallbackBin, fallbackHome := "", ""
	consider := func(cand, h string) {
		if cand == "" {
			return
		}
		if fallbackBin == "" {
			fallbackBin, fallbackHome = cand, h
		}
	}
	if h := fromShellPath(os.Getenv("JAVA_HOME")); h != "" {
		cand := javaBinIn(h)
		if cand != "" && javaMajor(cand) == 21 {
			return cand, h
		}
		consider(cand, h)
	}
	if j, err := exec.LookPath("java"); err == nil {
		h := filepath.Dir(filepath.Dir(j))
		if javaMajor(j) == 21 {
			return j, h
		}
		consider(j, h)
	}
	// Scan PUZZLE_JDK_ROOTS (colon/semicolon separated) up to 3 levels deep for a JDK 21.
	if env := os.Getenv("PUZZLE_JDK_ROOTS"); env != "" {
		var roots []string
		normalized := env
		if osKind() == "windows" {
			// Protect drive letters ("D:\...") before splitting on ':'.
			reDrive := regexp.MustCompile(`([A-Za-z]):([\\/])`)
			normalized = reDrive.ReplaceAllString(normalized, "$1\x00$2")
		}
		for _, part := range strings.FieldsFunc(normalized, func(r rune) bool { return r == ':' || r == ';' }) {
			part = strings.ReplaceAll(part, "\x00", ":")
			if p := fromShellPath(strings.TrimSpace(part)); p != "" {
				roots = append(roots, filepath.FromSlash(p))
			}
		}
		for _, rt := range roots {
			_ = filepath.WalkDir(rt, func(path string, d os.DirEntry, err error) error {
				if err != nil || d == nil || bin != "" {
					return nil
				}
				if !d.IsDir() {
					return nil
				}
				rel, rerr := filepath.Rel(rt, path)
				if rerr == nil && rel != "." && strings.Count(rel, string(filepath.Separator)) >= 3 {
					return filepath.SkipDir
				}
				if cand := javaBinIn(path); cand != "" && javaMajor(cand) == 21 {
					bin, home = cand, path
					return filepath.SkipAll
				}
				return nil
			})
			if bin != "" {
				break
			}
		}
	}
	if bin == "" {
		return fallbackBin, fallbackHome
	}
	return bin, home
}

func findPython() string {
	var candidates []string
	for _, env := range []string{"PUZZLE_PYTHON", "PYTHON"} {
		if v := fromShellPath(os.Getenv(env)); v != "" {
			if fileExists(v) {
				candidates = append(candidates, v)
			} else if p, err := exec.LookPath(v); err == nil {
				candidates = append(candidates, p)
			}
		}
	}
	for _, name := range []string{"python3", "python", "py"} {
		if p, err := exec.LookPath(name); err == nil {
			candidates = append(candidates, p)
		}
	}
	// Windows ships a Store alias stub for python3 that exits non-zero; verify by running it.
	for _, c := range candidates {
		out, err := exec.Command(c, "--version").CombinedOutput()
		if err == nil && strings.HasPrefix(strings.TrimSpace(string(out)), "Python 3") {
			return c
		}
	}
	return ""
}

func findMojmapJar() string {
	if meta := fromShellPath(os.Getenv("PUZZLE_META")); meta != "" {
		cand := filepath.Join(meta, ".puzzle", "game", "minecraft-1.21.1-mojmap.jar")
		if fileExists(cand) {
			return cand
		}
	}
	patterns := []string{
		filepath.Join(root, "run-*", ".puzzle", "game", "minecraft-1.21.1-mojmap.jar"),
		filepath.Join(root, "matrix", "packs", "*", "game", ".puzzle", "game", "minecraft-1.21.1-mojmap.jar"),
	}
	for _, pat := range patterns {
		if ms, _ := filepath.Glob(pat); len(ms) > 0 {
			return ms[0]
		}
	}
	return ""
}
