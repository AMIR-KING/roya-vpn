# Vendored AmneziaWG tunnel (Roya VPN vc58)

- Source: https://github.com/amnezia-vpn/amneziawg-android commit 2323d14f1ce3d6bca9129e22d93701636b0250d6 (tunnel module only, versionName 3.1.5)
- Submodules pinned by upstream: amneziawg-tools ee0f0a9aa34ff0a0da4b3433b9512781cfe02843 (v3.1.20260812), elf-cleaner 7efc05090675ec6161b7def862728086a26c3b1f (tests omitted)
- Core: tools/libwg-go/amneziawg-go = https://github.com/amnezia-vpn/amneziawg-go tag v3.1.20261221 (1015ffbe5c7c17b1911521bdd9c8f63b8bfc5c11), wired via go.mod replace. Tests omitted.
- Roya patches: Gradle integration (namespace/ABI/package name), Reserved (WARP client_id) end-to-end in Peer parser + UAPI + packet header stamp/mask, awgVersion fallback, socketDirectory ldflags /v3 path.
- Licences: tunnel Apache-2.0 (see ../COPYING equivalents in NOTICE), amneziawg-go MIT (tools/libwg-go/amneziawg-go/LICENSE).
