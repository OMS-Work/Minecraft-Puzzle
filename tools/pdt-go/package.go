// Puzzle — Copyright (C) 2026 OMS Work! — AGPL-3.0-or-later + commercial license (see COMMERCIAL.md). WIP / incomplete.
package main

import (
	"archive/zip"
	"encoding/json"
	"fmt"
	"io"
	"os"
	"os/exec"
	"path/filepath"
	"runtime"
	"strings"
)

const packageVersion = "0.1.0"

func cmdStatus(argv []string) int {
	fs := newFlagSet("status")
	_ = fs.Parse(argv)
	matrixDir := filepath.Join(root, "matrix")
	for _, side := range []string{"server", "client"} {
		p := filepath.Join(matrixDir, "pack-"+side+".json")
		data, err := os.ReadFile(p)
		if err != nil {
			fmt.Printf("%s: no matrix result\n", side)
			continue
		}
		// Parse lightweight fields without depending on a fixed schema.
		s := string(data)
		fmt.Printf("%s: %s\n", side, summarizePackJSON(s))
	}
	issueCount := 0
	if data, err := os.ReadFile(filepath.Join(matrixDir, "issues.json")); err == nil {
		var rep IssueReport
		if json.Unmarshal(data, &rep) == nil {
			issueCount = len(rep.Issues)
			fmt.Printf("issues: %d unique, events: P0=%d P1=%d P2=%d (logs=%d)\n", issueCount,
				rep.Counts["P0"], rep.Counts["P1"], rep.Counts["P2"], len(rep.Logs))
		} else {
			fmt.Printf("issues: %d\n", issueCount)
		}
	} else {
		fmt.Printf("issues: %d\n", issueCount)
	}
	archive := filepath.Join(root, "dist", fmt.Sprintf("Puzzle-%s.zip", packageVersion))
	if fileExists(archive) {
		fmt.Printf("package: yes (%s)\n", filepath.Base(archive))
	} else {
		fmt.Printf("package: no (%s)\n", filepath.Base(archive))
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
		fmt.Fprintf(os.Stderr, "pdt package: warning: build Go pdt binary: %v\n", err)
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
