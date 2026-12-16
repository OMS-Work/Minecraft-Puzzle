//go:build windows

// Puzzle — Copyright (C) 2026 OMS Work! — AGPL-3.0-or-later + commercial license (see COMMERCIAL.md). WIP / incomplete.
package main

import (
	"fmt"
	"os/exec"
	"syscall"
)

func setDetached(cmd *exec.Cmd) {
	// CREATE_NEW_PROCESS_GROUP
	cmd.SysProcAttr = &syscall.SysProcAttr{CreationFlags: 0x00000200}
}

func killTree(cmd *exec.Cmd, force bool) {
	if cmd == nil || cmd.Process == nil {
		return
	}
	if force {
		_ = exec.Command("taskkill", "/T", "/F", "/PID", fmt.Sprint(cmd.Process.Pid)).Run()
	} else {
		_ = exec.Command("taskkill", "/T", "/PID", fmt.Sprint(cmd.Process.Pid)).Run()
		_ = cmd.Process.Kill()
	}
}

func killPortListener(port int) {
	// Best effort on Windows: no lsof equivalent in standard distribution.
	_ = port
}
