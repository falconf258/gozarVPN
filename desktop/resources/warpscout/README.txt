warpscout.exe = WARPSCOUT 0.19.0 (MIT, see LICENSE.txt), Cloudflare WARP endpoint scanner. Used only to find WARP addresses that work on this network; it scans with the app's own WARP keys.
Built from https://github.com/vernette/warpscout tag v0.19.0 (commit 2ffee8f) with Go 1.27.2: CGO_ENABLED=0 go build -trimpath -buildvcs=false -ldflags "-s -w -X main.version=0.19.0"
SHA-256: 303DEF4276DACAAA4D68AE71E245FB5C0A4910BFC6CAFABE97A13586FE6F7A74
