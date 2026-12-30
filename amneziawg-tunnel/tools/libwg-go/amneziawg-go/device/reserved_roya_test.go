package device

import (
	"encoding/binary"
	"testing"
)

func TestReservedStampAndMask(t *testing.T) {
	d := &Device{log: NewLogger(LogLevelSilent, "")}
	d.headers.init.Store(UintRange(uint64(1)<<32 | 1))
	d.headers.response.Store(UintRange(uint64(2)<<32 | 2))
	d.headers.cookie.Store(UintRange(uint64(3)<<32 | 3))
	d.headers.transport.Store(UintRange(uint64(4)<<32 | 4))
	d.reserved.Store(10 | 20<<8 | 30<<16)

	pkt := make([]byte, MessageResponseSize)
	binary.LittleEndian.PutUint32(pkt, 2)
	d.stampReserved(pkt)
	if pkt[1] != 10 || pkt[2] != 20 || pkt[3] != 30 {
		t.Fatalf("stamp failed: %v", pkt[:4])
	}
	size, typ, _ := d.DeterminePacketTypeAndPadding(pkt, make([]byte, 4))
	if typ != MessageResponseType || size != MessageResponseSize {
		t.Fatalf("determine with reserved failed: size=%d type=%d", size, typ)
	}
	// UAPI peer line sets reserved
	peer := &ipcSetPeer{Peer: &Peer{}}
	peer.device = d
	if err := d.handlePeerLine(peer, "reserved", "1,2,3"); err != nil {
		t.Fatal(err)
	}
	if got := d.reserved.Load(); got != 1|2<<8|3<<16 {
		t.Fatalf("uapi reserved = %x", got)
	}
	if err := d.handlePeerLine(peer, "reserved", "1,2,999"); err == nil {
		t.Fatal("expected error for reserved byte > 255")
	}
}
