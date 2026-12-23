//go:build windows

// Udhëzuesi i French Tacos: një dritare e vetme me hapat në shqip. Gjithçka është brenda këtij skedari .exe.
package main

import (
	"embed"
	"io/fs"
	"net"
	"net/http"
	"os"
	"os/exec"
	"path/filepath"
	"syscall"
	"unsafe"

	"github.com/jchv/go-webview2"
	"github.com/jchv/go-webview2/webviewloader"
)

//go:embed web
var web embed.FS

// Vetëm këto mund të hapen nga butonat e udhëzuesit.
var hapjet = map[string]string{
	"aplikacioni": "http://localhost:3000/",
	"paneli":      "http://localhost:3000/paneli",
	"stafi":       "http://localhost:3000/stafi",
	"zip":         "https://github.com/seadmustafa/FrenchTacos/releases/download/windows/FrenchTacos-Windows.zip",
	"apple":       "https://account.apple.com/",
	"loget":       `C:\FrenchTacos\logs`,
}

func main() {
	faqja, _ := fs.Sub(web, "web")
	listener, err := net.Listen("tcp", "127.0.0.1:0")
	if err != nil {
		gabim("Udhëzuesi nuk u hap: " + err.Error())
		return
	}
	adresa := "http://" + listener.Addr().String()

	mux := http.NewServeMux()
	mux.Handle("GET /", http.FileServerFS(faqja))
	mux.HandleFunc("POST /hap/{cfare}", func(w http.ResponseWriter, r *http.Request) {
		cfare, ok := hapjet[r.PathValue("cfare")]
		if !ok || r.Header.Get("Origin") != adresa {
			http.NotFound(w, r)
			return
		}
		if r.PathValue("cfare") == "loget" {
			if _, err := os.Stat(cfare); err != nil {
				gabim("Dosja " + cfare + " nuk ekziston ende. Instalo së pari aplikacionin.")
				return
			}
		}
		hap(cfare)
	})
	go http.Serve(listener, mux)

	if versioni, err := webviewloader.GetInstalledVersion(); err == nil && versioni != "" {
		// Dritarja matet në pikselë të ekranit, ndaj rritet bashkë me zmadhimin e Windows-it.
		dpi, _, _ := user32.NewProc("GetDpiForSystem").Call()
		px := func(n uint) uint { return n * uint(dpi) / 96 }
		dritarja := webview2.NewWithOptions(webview2.WebViewOptions{
			AutoFocus: true,
			DataPath:  filepath.Join(os.Getenv("LOCALAPPDATA"), "FrenchTacosUdhezuesi"),
			WindowOptions: webview2.WindowOptions{
				Title: "French Tacos - Udhëzuesi", Width: px(1220), Height: px(760), IconId: 2, Center: true,
			},
		})
		if dritarja != nil {
			defer dritarja.Destroy()
			dritarja.SetSize(int(px(900)), int(px(600)), webview2.HintMin)
			dritarja.Navigate(adresa)
			dritarja.Run()
			return
		}
	}
	// Pa WebView2: e njëjta faqe në Edge, ose në shfletuesin e zakonshëm.
	profili := filepath.Join(os.Getenv("LOCALAPPDATA"), "FrenchTacosUdhezuesi", "edge")
	for _, baza := range []string{os.Getenv("ProgramFiles(x86)"), os.Getenv("ProgramFiles")} {
		edge := filepath.Join(baza, `Microsoft\Edge\Application\msedge.exe`)
		if _, err := os.Stat(edge); err == nil {
			exec.Command(edge, "--app="+adresa, "--window-size=1220,760", "--no-first-run", "--user-data-dir="+profili).Run()
			return
		}
	}
	hap(adresa)
	gabim("Udhëzuesi u hap në shfletues. Mbylle këtë dritare kur të mbarosh.")
}

var (
	shell32 = syscall.NewLazyDLL("shell32.dll")
	user32  = syscall.NewLazyDLL("user32.dll")
)

func utf16(s string) uintptr {
	p, _ := syscall.UTF16PtrFromString(s)
	return uintptr(unsafe.Pointer(p))
}

func hap(cfare string) {
	shell32.NewProc("ShellExecuteW").Call(0, utf16("open"), utf16(cfare), 0, 0, 1)
}

func gabim(teksti string) {
	user32.NewProc("MessageBoxW").Call(0, utf16(teksti), utf16("French Tacos"), 0x40)
}
