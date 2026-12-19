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
	"archive/zip"
	"encoding/json"
	"fmt"
	"io"
	"os"
	"os/exec"
	"path/filepath"
	"regexp"
	"runtime"
	"strings"
	"time"
)

const packageVersion = "0.1.0"

type statusReport struct {
	Server        string         `json:"server"`
	Client        string         `json:"client"`
	IssuesUnique  int            `json:"issues_unique"`
	IssueCounts   map[string]int `json:"issue_counts,omitempty"`
	IssueLogs     int            `json:"issue_logs"`
	Audit         string         `json:"audit"`
	AuditProblems int            `json:"audit_problems"`
	MissingAPIs   int            `json:"missing_apis"`
	Package       string         `json:"package"`
	LatestLog     string         `json:"latest_log,omitempty"`
	LatestLogTime string         `json:"latest_log_time,omitempty"`
}

func cmdStatus(argv []string) int {
	fs := newFlagSet("status")
	asJSON := fs.Bool("json", false, "print JSON report")
	if err := fs.Parse(argv); err != nil {
		return 2
	}
	matrixDir := filepath.Join(root, "matrix")
	rep := statusReport{Server: "no matrix result", Client: "no matrix result",
		Package: "no", Audit: "no audit result", MissingAPIs: -1}
	for _, side := range []string{"server", "client"} {
		p := filepath.Join(matrixDir, "pack-"+side+".json")
		data, err := os.ReadFile(p)
		if err != nil {
			continue
		}
		s := summarizePackJSON(string(data))
		if side == "server" {
			rep.Server = s
		} else {
			rep.Client = s
		}
	}
	if data, err := os.ReadFile(filepath.Join(matrixDir, "issues.json")); err == nil {
		var ir IssueReport
		if json.Unmarshal(data, &ir) == nil {
			rep.IssuesUnique = len(ir.Issues)
			rep.IssueCounts = ir.Counts
			rep.IssueLogs = len(ir.Logs)
		}
	}
	if data, err := os.ReadFile(filepath.Join(matrixDir, "audit.json")); err == nil {
		var ar auditResult
		if json.Unmarshal(data, &ar) == nil {
			rep.AuditProblems = ar.Problems
			rep.Audit = fmt.Sprintf("%d problems (%d tools checked)", ar.Problems, ar.Checks)
		}
	} else if data, err := os.ReadFile(filepath.Join(matrixDir, "audit.md")); err == nil {
		if m := regexp.MustCompile(`problems:\s*(\d+)`).FindSubmatch(data); m != nil {
			fmt.Sscanf(string(m[1]), "%d", &rep.AuditProblems)
			rep.Audit = fmt.Sprintf("%d problems (from audit.md)", rep.AuditProblems)
		}
	}
	if data, err := os.ReadFile(filepath.Join(matrixDir, "missing-apis.json")); err == nil {
		var missing map[string][]string
		if json.Unmarshal(data, &missing) == nil {
			rep.MissingAPIs = len(missing)
		}
	}
	archive := filepath.Join(root, "dist", fmt.Sprintf("Puzzle-%s.zip", packageVersion))
	if st, err := os.Stat(archive); err == nil {
		rep.Package = fmt.Sprintf("yes (%s, %d KiB)", filepath.Base(archive), st.Size()/1024)
	} else {
		rep.Package = fmt.Sprintf("no (%s)", filepath.Base(archive))
	}
	var latest string
	var latestTime time.Time
	if logs, _ := resolveLogFiles(nil, nil); len(logs) > 0 {
		for _, l := range logs {
			if st, err := os.Stat(l); err == nil && (latest == "" || st.ModTime().After(latestTime)) {
				latest, latestTime = l, st.ModTime()
			}
		}
		if latest != "" {
			rep.LatestLog = rel(latest)
			rep.LatestLogTime = latestTime.Format(time.RFC3339)
		}
	}
	if *asJSON {
		fmt.Print(mustJSON(rep))
		return 0
	}
	fmt.Printf("server: %s\n", rep.Server)
	fmt.Printf("client: %s\n", rep.Client)
	if rep.IssueCounts != nil {
		fmt.Printf("issues: %d unique, events: P0=%d P1=%d P2=%d (logs=%d)\n", rep.IssuesUnique,
			rep.IssueCounts["P0"], rep.IssueCounts["P1"], rep.IssueCounts["P2"], rep.IssueLogs)
	} else {
		fmt.Printf("issues: 0\n")
	}
	fmt.Printf("audit: %s\n", rep.Audit)
	if rep.MissingAPIs >= 0 {
		fmt.Printf("missing APIs: %d classes\n", rep.MissingAPIs)
	} else {
		fmt.Printf("missing APIs: no scan result\n")
	}
	fmt.Printf("package: %s\n", rep.Package)
	if rep.LatestLog != "" {
		fmt.Printf("latest log: %s (%s)\n", rep.LatestLog, rep.LatestLogTime)
	}
	return 0
}

func summarizePackJSON(s string) string {
	// Prefer the "mixed" object if present; otherwise read top-level fields.
	keys := []string{"booted", "loaded", "failed", "mods", "seconds"}
	part := s
	if idx := strings.Index(s, `"mixed"`); idx >= 0 {
		part = s[idx:]
	}
	var out []string
	for _, k := range keys {
		if v := jsonScalar(part, k); v != "" {
			out = append(out, k+"="+v)
		}
	}
	if len(out) == 0 {
		return "unparseable"
	}
	return strings.Join(out, " ")
}

func jsonScalar(s, key string) string {
	needle := `"` + key + `"`
	idx := strings.Index(s, needle)
	if idx < 0 {
		return ""
	}
	rest := s[idx+len(needle):]
	colon := strings.Index(rest, ":")
	if colon < 0 {
		return ""
	}
	rest = strings.TrimSpace(rest[colon+1:])
	if strings.HasPrefix(rest, `"`) {
		rest = rest[1:]
		if end := strings.Index(rest, `"`); end >= 0 {
			return rest[:end]
		}
		return ""
	}
	end := strings.IndexAny(rest, ",}\n\r\t ")
	if end < 0 {
		return rest
	}
	return rest[:end]
}

func cmdPackage(argv []string) int {
	fs := newFlagSet("package")
	_ = fs.Parse(argv)
	jar := filepath.Join(root, "build", "puzzle.jar")
	if !fileExists(jar) {
		fmt.Fprintln(os.Stderr, "error: build/puzzle.jar missing; run ./build.sh first")
		return 1
	}
	target := filepath.Join(root, "dist", fmt.Sprintf("Puzzle-%s", packageVersion))
	_ = os.RemoveAll(target)
	if err := os.MkdirAll(target, 0o755); err != nil {
		fmt.Fprintf(os.Stderr, "pdt package: mkdir: %v\n", err)
		return 1
	}
	fail := func(err error) int {
		fmt.Fprintf(os.Stderr, "pdt package: %v\n", err)
		return 1
	}
	if err := copyFile(jar, filepath.Join(target, "puzzle.jar"), false); err != nil {
		return fail(err)
	}
	if err := copyFile(filepath.Join(root, "puzzle"), filepath.Join(target, "puzzle"), true); err != nil {
		return fail(err)
	}
	if err := copyFile(filepath.Join(root, "README.md"), filepath.Join(target, "README.md"), false); err != nil {
		return fail(err)
	}
	for _, dir := range []string{"libs", "docs", "tools"} {
		if dirExists(filepath.Join(root, dir)) {
			if err := copyDir(filepath.Join(root, dir), filepath.Join(target, dir)); err != nil {
				return fail(err)
			}
		}
	}
	if err := copyFile(filepath.Join(root, "pdt"), filepath.Join(target, "pdt"), true); err != nil {
		return fail(err)
	}

	// Prebuild the Go PDT binary for the current platform into tools/bin.
	if err := buildPdtBinary(filepath.Join(target, "tools", "bin")); err != nil {
		return fail(fmt.Errorf("build Go pdt binary: %w", err))
	}

	demos := filepath.Join(target, "demo-mod")
	if err := os.MkdirAll(demos, 0o755); err != nil {
		return fail(err)
	}
	if matches, _ := filepath.Glob(filepath.Join(root, "run-test", "mods", "*.jar")); len(matches) > 0 {
		for _, m := range matches {
			_ = copyFile(m, filepath.Join(demos, filepath.Base(m)), false)
		}
	}

	required := []string{
		"README.md", "docs/RELEASE.md", "docs/CHANGELOG.md", "docs/PDT.md",
		"puzzle.jar", "puzzle", "pdt", "tools/pdt-go/main.go",
	}
	for _, req := range required {
		if !exists(filepath.Join(target, filepath.FromSlash(req))) {
			fmt.Fprintf(os.Stderr, "error: missing %s in package\n", req)
			return 1
		}
	}

	archive := filepath.Join(root, "dist", fmt.Sprintf("Puzzle-%s.zip", packageVersion))
	_ = os.Remove(archive)
	if err := zipDir(target, archive); err != nil {
		return fail(err)
	}
	st, _ := os.Stat(archive)
	size := int64(0)
	if st != nil {
		size = st.Size()
	}
	fmt.Printf("packaged %s\n", rel(target))
	fmt.Printf("packaged %s (%d KiB)\n", rel(archive), size/1024)
	return 0
}

func binaryName() string {
	if runtime.GOOS == "windows" {
		return fmt.Sprintf("pdt-%s-%s.exe", runtime.GOOS, runtime.GOARCH)
	}
	return fmt.Sprintf("pdt-%s-%s", runtime.GOOS, runtime.GOARCH)
}

func buildPdtBinary(outDir string) error {
	if err := os.MkdirAll(outDir, 0o755); err != nil {
		return err
	}
	goBin, err := exec.LookPath("go")
	if err != nil {
		// Fallback: reuse an existing built binary.
		fallback := filepath.Join(root, "build", "pdt", binaryName())
		if fileExists(fallback) {
			return copyFile(fallback, filepath.Join(outDir, binaryName()), true)
		}
		return fmt.Errorf("go not found in PATH: %w", err)
	}
	out := filepath.Join(outDir, binaryName())
	cmd := exec.Command(goBin, "build", "-trimpath", "-o", out, ".")
	cmd.Dir = filepath.Join(root, "tools", "pdt-go")
	cmd.Env = append(os.Environ(), "CGO_ENABLED=0")
	if data, err := cmd.CombinedOutput(); err != nil {
		return fmt.Errorf("go build: %v: %s", err, strings.TrimSpace(string(data)))
	}
	return nil
}

func exists(p string) bool {
	_, err := os.Stat(p)
	return err == nil
}

func copyFile(src, dst string, executable bool) error {
	in, err := os.Open(src)
	if err != nil {
		return err
	}
	defer in.Close()
	if err := os.MkdirAll(filepath.Dir(dst), 0o755); err != nil {
		return err
	}
	out, err := os.Create(dst)
	if err != nil {
		return err
	}
	if _, err := io.Copy(out, in); err != nil {
		out.Close()
		return err
	}
	if err := out.Close(); err != nil {
		return err
	}
	if executable {
		_ = os.Chmod(dst, 0o755)
	}
	return nil
}

func copyDir(src, dst string) error {
	return filepath.Walk(src, func(path string, info os.FileInfo, err error) error {
		if err != nil {
			return err
		}
		relPath, err := filepath.Rel(src, path)
		if err != nil {
			return err
		}
		if relPath == "." {
			return os.MkdirAll(dst, 0o755)
		}
		if strings.Contains(relPath, "__pycache__") || strings.HasSuffix(relPath, ".pyc") {
			if info.IsDir() {
				return filepath.SkipDir
			}
			return nil
		}
		target := filepath.Join(dst, relPath)
		if info.IsDir() {
			return os.MkdirAll(target, 0o755)
		}
		execBit := info.Mode()&0o111 != 0
		return copyFile(path, target, execBit)
	})
}

func zipDir(srcDir, archive string) error {
	if err := os.MkdirAll(filepath.Dir(archive), 0o755); err != nil {
		return err
	}
	out, err := os.Create(archive)
	if err != nil {
		return err
	}
	defer out.Close()
	zw := zip.NewWriter(out)
	defer zw.Close()
	return filepath.Walk(srcDir, func(path string, info os.FileInfo, err error) error {
		if err != nil || info.IsDir() {
			return err
		}
		relPath, err := filepath.Rel(filepath.Dir(srcDir), path)
		if err != nil {
			return err
		}
		hdr, err := zip.FileInfoHeader(info)
		if err != nil {
			return err
		}
		hdr.Name = filepath.ToSlash(relPath)
		hdr.Method = zip.Deflate
		w, err := zw.CreateHeader(hdr)
		if err != nil {
			return err
		}
		f, err := os.Open(path)
		if err != nil {
			return err
		}
		_, err = io.Copy(w, f)
		f.Close()
		return err
	})
}
