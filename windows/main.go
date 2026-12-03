package main

import (
	"bufio"
	"crypto/rand"
	"encoding/json"
	"fmt"
	"net"
	"os"
	"strings"
	"sync"
	"time"

	"github.com/atotto/clipboard"
)

type message struct {
	Type string `json:"type"`
	Pin  string `json:"pin,omitempty"`
	Text string `json:"text,omitempty"`
}

var (
	pinMu sync.RWMutex
	pin   = randomPin()
	connMu sync.Mutex
	conn   net.Conn
)

func randomPin() string {
	b := make([]byte, 3)
	if _, err := rand.Read(b); err != nil {
		return "123456"
	}
	n := int(b[0])*65536 + int(b[1])*256 + int(b[2])
	n = n % 900000 + 100000
	return fmt.Sprintf("%06d", n)
}

func main() {
	fmt.Printf("Clipboard Sync for Windows\n\nPIN: %s\n\nKeep this window open.\n", pin)

	go discoveryServer()
	go pollWindowsClipboard()

	listener, err := net.Listen("tcp4", "0.0.0.0:8765")
	if err != nil {
		fmt.Println("Could not start server:", err)
		fmt.Println("Press Enter to close.")
		bufio.NewReader(os.Stdin).ReadBytes('\n')
		return
	}
	defer listener.Close()
	fmt.Println("Waiting for a phone on the local network...")

	for {
		c, err := listener.Accept()
		if err != nil {
			continue
		}
		go handle(c)
	}
}

func discoveryServer() {
	pc, err := net.ListenPacket("udp4", ":8766")
	if err != nil {
		return
	}
	defer pc.Close()
	buf := make([]byte, 2048)
	for {
		n, addr, err := pc.ReadFrom(buf)
		if err != nil || strings.TrimSpace(string(buf[:n])) != "CLIPSYNC_DISCOVER" {
			continue
		}
		pc.WriteTo([]byte(fmt.Sprintf("CLIPSYNC_SERVER|%d", 8765)), addr)
	}
}

func handle(c net.Conn) {
	authenticated := false
	scanner := bufio.NewScanner(c)
	scanner.Buffer(make([]byte, 4096), 2*1024*1024)

	for scanner.Scan() {
		var m message
		if json.Unmarshal(scanner.Bytes(), &m) != nil {
			continue
		}
		if m.Type == "auth" {
			pinMu.RLock()
			ok := m.Pin == pin
			pinMu.RUnlock()
			sendMessage(c, message{Type: "auth_result", Text: fmt.Sprintf("%t", ok)})
			if ok {
				authenticated = true
				connMu.Lock()
				conn = c
				connMu.Unlock()
			}
			continue
		}
		if !authenticated {
			continue
		}
		if m.Type == "set" {
			_ = clipboard.WriteAll(m.Text)
		}
	}

	connMu.Lock()
	if conn == c {
		conn = nil
	}
	connMu.Unlock()
	c.Close()
}

func sendMessage(c net.Conn, m message) {
	if c == nil {
		return
	}
	b, _ := json.Marshal(m)
	c.SetWriteDeadline(time.Now().Add(2 * time.Second))
	c.Write(append(b, '\n'))
}

func pollWindowsClipboard() {
	last := ""
	for {
		text, err := clipboard.ReadAll()
		if err == nil && text != "" && text != last {
			last = text
			connMu.Lock()
			c := conn
			connMu.Unlock()
			sendMessage(c, message{Type: "set", Text: text})
		}
		time.Sleep(300 * time.Millisecond)
	}
}
