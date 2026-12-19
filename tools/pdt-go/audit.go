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
	"bytes"
	"crypto/sha256"
	"encoding/json"
	"fmt"
	"os"
	"os/exec"
	"path/filepath"
	"regexp"
	"runtime"
	"sort"
	"strings"
	"sync"
)

var (
	reImport         = regexp.MustCompile(`(?m)^import\s+(?:static\s+)?([\w.*]+);\s*$`)
	reImportExact    = regexp.MustCompile(`(?m)^\s*import\s+(?:static\s+)?[\w.*]+;\s*$`)
	rePatchTransform = regexp.MustCompile(`new\s+PatchTransformer\(\s*"([^"]+)"\s*,\s*([A-Za-z0-9_]+)::`)
	reToolRef        = regexp.MustCompile(`tools/[A-Za-z0-9_./-]+\.(?:py|sh|go|jar)`)
	reJavaIdent      = regexp.MustCompile(`\b[A-Za-z_$][\w$]*\b`)
)

type auditResult struct {
	CompatClasses int      `json:"compat_classes"`
	JavaFiles     int      `json:"java_files"`
	UnusedImports int      `json:"unused_imports_heuristic"`
	Checks        int      `json:"tools_checked"`
	Problems      int      `json:"problems"`
	Failures      []string `json:"failures"`
}

func cmdAudit(argv []string) int {
	fs := newFlagSet("audit")
	outDir := fs.String("out", filepath.Join(root, "matrix"), "output directory")
	asJSON := fs.Bool("json", false, "print JSON report to stdout")
	noCache := fs.Bool("no-cache", false, "ignore cached go vet result")
	_ = fs.Parse(argv)

	res := runAudit(*noCache)
	res.Problems = len(res.Failures)
	if err := os.MkdirAll(*outDir, 0o755); err != nil {
		fmt.Fprintf(os.Stderr, "pdt audit: mkdir: %v\n", err)
		return 1
	}
	var b strings.Builder
	b.WriteString("# PDT audit\n\n")
	fmt.Fprintf(&b, "- tools checked: %d\n", res.Checks)
	fmt.Fprintf(&b, "- java files scanned: %d\n", res.JavaFiles)
	fmt.Fprintf(&b, "- compat classes: %d\n", res.CompatClasses)
	fmt.Fprintf(&b, "- unused imports (heuristic): %d\n", res.UnusedImports)
	fmt.Fprintf(&b, "- problems: %d\n\n", len(res.Failures))
	if len(res.Failures) == 0 {
		b.WriteString("- none\n")
	} else {
		for _, f := range res.Failures {
			fmt.Fprintf(&b, "- %s\n", f)
		}
	}
	report := b.String()
	if err := os.WriteFile(filepath.Join(*outDir, "audit.md"), []byte(report), 0o644); err != nil {
		fmt.Fprintf(os.Stderr, "pdt audit: write report: %v\n", err)
		return 1
	}
	if err := os.WriteFile(filepath.Join(*outDir, "audit.json"), []byte(mustJSON(res)), 0o644); err != nil {
		fmt.Fprintf(os.Stderr, "pdt audit: write json: %v\n", err)
		return 1
	}
	if *asJSON {
		fmt.Print(mustJSON(res))
	} else {
		fmt.Print(report)
	}
	if len(res.Failures) > 0 {
		return 1
	}
	return 0
}

func mustJSON(v any) string {
	jb, _ := json.MarshalIndent(v, "", "  ")
	return string(jb) + "\n"
}

func lineOfSubstring(path, needle string) int {
	data, err := os.ReadFile(path)
	if err != nil {
		return 0
	}
	for i, line := range strings.Split(strings.ReplaceAll(string(data), "\r\n", "\n"), "\n") {
		if strings.Contains(line, needle) {
			return i + 1
		}
	}
	return 0
}

func javaSourceRoots() []string {
	var roots []string
	for _, d := range []string{"src/main/java", "fabric-api-shim/src", "neoforge-shim/src", "forge-shim/src"} {
		p := filepath.Join(root, filepath.FromSlash(d))
		if dirExists(p) {
			roots = append(roots, p)
		}
	}
	return roots
}

func collectJavaFiles(roots []string) []string {
	var files []string
	for _, base := range roots {
		_ = filepath.Walk(base, func(path string, info os.FileInfo, err error) error {
			if err == nil && info != nil && !info.IsDir() && strings.HasSuffix(path, ".java") {
				files = append(files, path)
			}
			return nil
		})
	}
	sort.Strings(files)
	return files
}

// stripJavaCode removes comments, string and char literals so identifier checks ignore prose and strings.
func stripJavaCode(src string) string {
	var b strings.Builder
	b.Grow(len(src))
	i, n := 0, len(src)
	for i < n {
		c := src[i]
		switch {
		case c == '/' && i+1 < n && src[i+1] == '/':
			for i < n && src[i] != '\n' {
				i++
			}
			b.WriteByte(' ')
		case c == '/' && i+1 < n && src[i+1] == '*':
			i += 2
			for i+1 < n && !(src[i] == '*' && src[i+1] == '/') {
				i++
			}
			if i+1 < n {
				i += 2
			}
			b.WriteByte(' ')
		case c == '"' || c == '\'':
			quote := c
			i++
			for i < n {
				if src[i] == '\\' {
					i += 2
					continue
				}
				if src[i] == quote {
					i++
					break
				}
				i++
			}
			b.WriteByte(' ')
		default:
			b.WriteByte(c)
			i++
		}
	}
	return b.String()
}

func unusedImports(path string) int {
	data, err := os.ReadFile(path)
	if err != nil {
		return 0
	}
	text := string(data)
	if !strings.Contains(text, "import ") {
		return 0
	}
	matches := reImport.FindAllStringSubmatch(text, -1)
	if len(matches) == 0 {
		return 0
	}
	body := reImportExact.ReplaceAllString(stripJavaCode(text), "")
	idents := map[string]bool{}
	for _, m := range reJavaIdent.FindAllString(body, -1) {
		idents[m] = true
	}
	unused := 0
	for _, m := range matches {
		imp := m[1]
		if strings.HasSuffix(imp, ".*") {
			continue
		}
		simple := imp
		if idx := strings.LastIndex(simple, "."); idx >= 0 {
			simple = simple[idx+1:]
		}
		if !idents[simple] {
			unused++
		}
	}
	return unused
}

func shellFiles() []string {
	var shells []string
	for _, f := range []string{"build.sh", "puzzle", "pdt", "check.sh"} {
		if p := filepath.Join(root, f); fileExists(p) {
			shells = append(shells, p)
		}
	}
	_ = filepath.Walk(filepath.Join(root, "tools"), func(path string, info os.FileInfo, err error) error {
		if err == nil && info != nil && !info.IsDir() && strings.HasSuffix(path, ".sh") {
			shells = append(shells, path)
		}
		return nil
	})
	sort.Strings(shells)
	return shells
}

// findToolRefs extracts existing-syntax tool/... paths, skipping partial matches such as Java package names.
func findToolRefs(line string) []string {
	var out []string
	for _, loc := range reToolRef.FindAllStringIndex(line, -1) {
		if loc[0] > 0 {
			prev := line[loc[0]-1]
			if (prev >= 'a' && prev <= 'z') || (prev >= 'A' && prev <= 'Z') || (prev >= '0' && prev <= '9') ||
				prev == '_' || prev == '/' || prev == '.' || prev == '-' {
				continue
			}
		}
		out = append(out, line[loc[0]:loc[1]])
	}
	return out
}

type auditVetCache struct {
	Key      string   `json:"key"`
	Failures []string `json:"failures"`
}

func pdtGoCacheKey(goBin string) string {
	h := sha256.New()
	dir := filepath.Join(root, "tools", "pdt-go")
	entries, _ := os.ReadDir(dir)
	for _, e := range entries {
		if e.IsDir() || (!strings.HasSuffix(e.Name(), ".go") && e.Name() != "go.mod") {
			continue
		}
		h.Write([]byte(e.Name()))
		if data, err := os.ReadFile(filepath.Join(dir, e.Name())); err == nil {
			h.Write(data)
		}
	}
	if out, err := exec.Command(goBin, "version").CombinedOutput(); err == nil {
		h.Write(out)
	}
	return fmt.Sprintf("%x", h.Sum(nil))
}

func runAudit(noCache bool) auditResult {
	var res auditResult
	compat := filepath.Join(root, "src", "main", "java", "dev", "puzzle", "compat")
	entries, err := os.ReadDir(compat)
	if err != nil {
		res.Failures = append(res.Failures, "compat dir missing: "+err.Error())
		return res
	}
	var sources []string
	for _, e := range entries {
		if !e.IsDir() && strings.HasSuffix(e.Name(), ".java") {
			sources = append(sources, e.Name())
		}
	}
	sort.Strings(sources)
	res.CompatClasses = len(sources)
	pipelinePath := filepath.Join(compat, "CompatPatches.java")
	pipelineBytes, _ := os.ReadFile(pipelinePath)
	pipeline := string(pipelineBytes)

	type auditPart struct {
		failures []string
		checks   int
		unused   int
		java     int
	}
	parts := make([]auditPart, 7)

	var wg sync.WaitGroup

	// Part 0: compat static checks + unused imports on whole Java tree.
	wg.Add(1)
	go func() {
		defer wg.Done()
		var p auditPart
		// 1. Duplicate compat registration.
		for _, name := range sources {
			stem := strings.TrimSuffix(name, ".java")
			reCall := regexp.MustCompile(`\b` + regexp.QuoteMeta(stem) + `\.patch\(`)
			reRef := regexp.MustCompile(`\b` + regexp.QuoteMeta(stem) + `::patch\b`)
			registrations := len(reCall.FindAllString(pipeline, -1)) + len(reRef.FindAllString(pipeline, -1))
			if registrations > 1 {
				line := lineOfSubstring(pipelinePath, stem+".patch(")
				if line == 0 {
					line = lineOfSubstring(pipelinePath, stem+"::patch")
				}
				p.failures = append(p.failures, fmt.Sprintf("%s:%d: duplicate patch registration for %s (%d references)",
					rel(pipelinePath), line, stem, registrations))
			}
		}
		// 2. Registered PatchTransformer class references must have a source file.
		registered := map[string]bool{}
		for _, m := range rePatchTransform.FindAllStringSubmatch(pipeline, -1) {
			registered[m[2]] = true
		}
		for class := range registered {
			if !fileExists(filepath.Join(compat, class+".java")) {
				line := lineOfSubstring(pipelinePath, class+"::")
				p.failures = append(p.failures, fmt.Sprintf("%s:%d: registered compat class has no source: %s.java",
					rel(pipelinePath), line, class))
			}
		}
		// 3. Unreferenced compat classes (scan all Java sources once).
		javaFiles := collectJavaFiles(javaSourceRoots())
		p.java = len(javaFiles)
		var allJava strings.Builder
		for _, path := range javaFiles {
			if path == pipelinePath {
				continue
			}
			if data, err := os.ReadFile(path); err == nil {
				allJava.Write(data)
				allJava.WriteByte('\n')
			}
		}
		refText := allJava.String()
		for _, name := range sources {
			stem := strings.TrimSuffix(name, ".java")
			if stem == "CompatPatches" || stem == "GeneratedClasses" {
				continue
			}
			if !strings.Contains(refText, stem) {
				p.failures = append(p.failures, fmt.Sprintf("%s: unreferenced compat class %s",
					rel(filepath.Join(compat, name)), stem))
			}
		}
		// 4. Unused imports across Java sources (parallel workers).
		if len(javaFiles) > 0 {
			w := runtime.NumCPU()
			if w > len(javaFiles) {
				w = len(javaFiles)
			}
			if w < 1 {
				w = 1
			}
			counts := make([]int, len(javaFiles))
			jobs := make(chan int)
			var iwg sync.WaitGroup
			for i := 0; i < w; i++ {
				iwg.Add(1)
				go func() {
					defer iwg.Done()
					for idx := range jobs {
						counts[idx] = unusedImports(javaFiles[idx])
					}
				}()
			}
			for i := range javaFiles {
				jobs <- i
			}
			close(jobs)
			iwg.Wait()
			for _, n := range counts {
				p.unused += n
			}
		}
		p.checks++ // compat pipeline scan
		parts[0] = p
	}()

	// Part 1: shell syntax checks (parallel processes).
	wg.Add(1)
	go func() {
		defer wg.Done()
		var p auditPart
		bashBin := findBash()
		if bashBin == "" {
			parts[1] = p
			return
		}
		shells := shellFiles()
		p.checks = len(shells)
		outs := make([]string, len(shells))
		jobs := make(chan int)
		var swg sync.WaitGroup
		w := runtime.NumCPU()
		if w > len(shells) {
			w = len(shells)
		}
		if w < 1 {
			w = 1
		}
		for i := 0; i < w; i++ {
			swg.Add(1)
			go func() {
				defer swg.Done()
				for idx := range jobs {
					out, err := exec.Command(bashBin, "-n", shells[idx]).CombinedOutput()
					if err != nil {
						msg := strings.TrimSpace(string(out))
						if msg == "" {
							msg = err.Error()
						}
						lines := strings.Split(msg, "\n")
						outs[idx] = fmt.Sprintf("shell syntax: %s: %s", rel(shells[idx]), strings.TrimSpace(lines[len(lines)-1]))
					}
				}
			}()
		}
		for i := range shells {
			jobs <- i
		}
		close(jobs)
		swg.Wait()
		for _, s := range outs {
			if s != "" {
				p.failures = append(p.failures, s)
			}
		}
		parts[1] = p
	}()

	// Part 2: python syntax check.
	wg.Add(1)
	go func() {
		defer wg.Done()
		var p auditPart
		pyBin := findPython()
		if pyBin == "" {
			parts[2] = p
			return
		}
		var pyFiles []string
		_ = filepath.Walk(filepath.Join(root, "tools"), func(path string, info os.FileInfo, err error) error {
			if err == nil && info != nil && !info.IsDir() && strings.HasSuffix(path, ".py") {
				pyFiles = append(pyFiles, path)
			}
			return nil
		})
		sort.Strings(pyFiles)
		if len(pyFiles) > 0 {
			code := `import ast,sys
for p in sys.argv[1:]:
    try:
        ast.parse(open(p, encoding="utf-8").read(), filename=p)
    except SyntaxError as e:
        print(f"{p}:{e.lineno}: {e.msg}")
        sys.exit(1)
`
			args := append([]string{"-B", "-c", code}, pyFiles...)
			p.checks += len(pyFiles)
			if out, err := exec.Command(pyBin, args...).CombinedOutput(); err != nil {
				msg := strings.TrimSpace(string(out))
				if msg == "" {
					msg = err.Error()
				}
				p.failures = append(p.failures, "python syntax: "+strings.ReplaceAll(msg, root+string(filepath.Separator), ""))
			}
		}
		parts[2] = p
	}()

	// Part 3: stale references to tools/ scripts.
	wg.Add(1)
	go func() {
		defer wg.Done()
		var p auditPart
		seenRef := map[string]bool{}
		scanRefs := func(path string) {
			data, err := os.ReadFile(path)
			if err != nil {
				return
			}
			p.checks++
			for i, line := range strings.Split(strings.ReplaceAll(string(data), "\r\n", "\n"), "\n") {
				for _, ref := range findToolRefs(line) {
					if strings.ContainsAny(ref, "*$<>") {
						continue
					}
					if fileExists(filepath.Join(root, filepath.FromSlash(ref))) {
						continue
					}
					key := path + ":" + ref
					if seenRef[key] {
						continue
					}
					seenRef[key] = true
					p.failures = append(p.failures, fmt.Sprintf("%s:%d: missing tool reference: %s", rel(path), i+1, ref))
				}
			}
		}
		for _, f := range []string{"build.sh", "puzzle", "pdt", "check.sh"} {
			if pth := filepath.Join(root, f); fileExists(pth) {
				scanRefs(pth)
			}
		}
		_ = filepath.Walk(filepath.Join(root, "tools"), func(path string, info os.FileInfo, err error) error {
			if err == nil && info != nil && !info.IsDir() {
				ext := strings.ToLower(filepath.Ext(path))
				if ext == ".py" || ext == ".sh" {
					scanRefs(path)
				}
			}
			return nil
		})
		parts[3] = p
	}()

	// Part 4: gofmt check (normalized line endings so CRLF checkouts do not false-positive).
	wg.Add(1)
	go func() {
		defer wg.Done()
		var p auditPart
		gofmt, err := exec.LookPath("gofmt")
		if err != nil {
			parts[4] = p
			return
		}
		entries, err := os.ReadDir(filepath.Join(root, "tools", "pdt-go"))
		if err != nil {
			parts[4] = p
			return
		}
		for _, e := range entries {
			if e.IsDir() || !strings.HasSuffix(e.Name(), ".go") {
				continue
			}
			path := filepath.Join(root, "tools", "pdt-go", e.Name())
			data, err := os.ReadFile(path)
			if err != nil {
				continue
			}
			p.checks++
			cmd := exec.Command(gofmt)
			cmd.Stdin = bytes.NewReader(data)
			out, err := cmd.Output()
			if err == nil {
				cur := strings.ReplaceAll(string(data), "\r\n", "\n")
				want := strings.ReplaceAll(string(out), "\r\n", "\n")
				if cur != want {
					p.failures = append(p.failures, "gofmt needed: "+rel(path))
				}
			}
		}
		parts[4] = p
	}()

	// Part 5: go vet check (cached on source + Go toolchain hash to avoid slow repeat runs).
	wg.Add(1)
	go func() {
		defer wg.Done()
		var p auditPart
		goBin, err := exec.LookPath("go")
		if err != nil {
			parts[5] = p
			return
		}
		pdtDir := filepath.Join(root, "tools", "pdt-go")
		if !dirExists(pdtDir) {
			parts[5] = p
			return
		}
		key := pdtGoCacheKey(goBin)
		cachePath := filepath.Join(root, ".puzzle-cache", "pdt-audit-cache.json")
		if !noCache {
			if data, err := os.ReadFile(cachePath); err == nil {
				var cached auditVetCache
				if json.Unmarshal(data, &cached) == nil && cached.Key == key {
					p.failures = cached.Failures
					p.checks++
					parts[5] = p
					return
				}
			}
		}
		cmd := exec.Command(goBin, "vet", "./...")
		cmd.Dir = pdtDir
		out, err := cmd.CombinedOutput()
		if err != nil {
			lines := strings.Split(strings.TrimSpace(string(out)), "\n")
			for i, line := range lines {
				if i >= 10 {
					p.failures = append(p.failures, "go vet: ... (truncated)")
					break
				}
				if line != "" {
					p.failures = append(p.failures, "go vet: "+line)
				}
			}
			if strings.TrimSpace(string(out)) == "" {
				p.failures = append(p.failures, "go vet failed: "+err.Error())
			}
		}
		_ = os.MkdirAll(filepath.Dir(cachePath), 0o755)
		if data, err := json.MarshalIndent(auditVetCache{Key: key, Failures: p.failures}, "", "  "); err == nil {
			_ = os.WriteFile(cachePath, append(data, '\n'), 0o644)
		}
		p.checks++
		parts[5] = p
	}()

	// Count Go PDT source files as tools checked.
	wg.Add(1)
	go func() {
		defer wg.Done()
		var p auditPart
		if entries, err := os.ReadDir(filepath.Join(root, "tools", "pdt-go")); err == nil {
			for _, e := range entries {
				if !e.IsDir() && strings.HasSuffix(e.Name(), ".go") {
					p.checks++
				}
			}
		}
		parts[6] = p
	}()

	wg.Wait()
	for _, p := range parts {
		res.Checks += p.checks
		res.UnusedImports += p.unused
		if p.java > res.JavaFiles {
			res.JavaFiles = p.java
		}
		res.Failures = append(res.Failures, p.failures...)
	}
	return res
}
