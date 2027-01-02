import { useEffect, useRef, useState, type FormEvent } from 'react';
import { Send, X } from 'lucide-react';
import type { AppLang } from '../i18n/strings.ts';
import { haptics } from '../services/haptics.ts';
import { observeMessages, sendMessage } from '../services/repository.ts';
import type { ChatMessage, Ride } from '../types/models.ts';

interface ChatDrawerProps {
  ride: Ride;
  currentUid: string;
  currentName: string;
  lang: AppLang;
  onClose: () => void;
}

export function ChatDrawer({ ride, currentUid, currentName, lang, onClose }: ChatDrawerProps) {
  const isAr = lang === 'ar';
  const [messages, setMessages] = useState<ChatMessage[]>([]);
  const [pendingMessages, setPendingMessages] = useState<ChatMessage[]>([]);
  const [text, setText] = useState('');
  const [sending, setSending] = useState(false);
  const endRef = useRef<HTMLDivElement | null>(null);

  useEffect(() => {
    return observeMessages(ride.id, (list) => {
      setMessages(list);
      setPendingMessages((prev) =>
        prev.filter((p) => !list.some((r) => r.senderId === p.senderId && r.text === p.text)),
      );
    });
  }, [ride.id]);

  const combinedMessages = [...messages, ...pendingMessages];

  useEffect(() => {
    endRef.current?.scrollIntoView({ behavior: 'smooth' });
  }, [combinedMessages.length]);

  async function handleSend(e: FormEvent) {
    e.preventDefault();
    const clean = text.trim();
    if (!clean || sending) return;
    haptics.tap();
    const tempId = `opt_${Date.now()}`;
    const optimistic: ChatMessage = {
      id: tempId,
      rideId: ride.id,
      riderId: ride.riderId,
      driverId: ride.driverId,
      senderId: currentUid,
      senderName: currentName,
      text: clean,
      createdAtMillis: Date.now(),
    };
    setPendingMessages((prev) => [...prev, optimistic]);
    setSending(true);
    setText('');
    try {
      await sendMessage(ride, currentName, clean);
      setPendingMessages((prev) => prev.filter((p) => p.id !== tempId));
    } catch {
      haptics.reject();
      setPendingMessages((prev) => prev.filter((p) => p.id !== tempId));
      setText(clean);
    } finally {
      setSending(false);
    }
  }

  const peerName = currentUid === ride.riderId ? ride.driverName : ride.riderName;

  return (
    <div className="modal-backdrop" onClick={onClose} dir={isAr ? 'rtl' : 'ltr'}>
      <div
        className="modal-card stack"
        style={{ height: '72dvh', display: 'flex', flexDirection: 'column', gap: 12 }}
        onClick={(e) => e.stopPropagation()}
      >
        <div className="row-between">
          <div>
            <div style={{ fontWeight: 800, fontSize: 16 }}>
              {isAr ? `محادثة مع ${peerName}` : `Chat with ${peerName}`}
            </div>
            <div className="small muted">
              {ride.pickupName} → {ride.dropoffName}
            </div>
          </div>
          <button className="btn-icon" type="button" onClick={onClose} aria-label="Close">
            <X size={18} />
          </button>
        </div>

        <div
          style={{
            flex: 1,
            minHeight: 0,
            overflowY: 'auto',
            display: 'flex',
            flexDirection: 'column',
            gap: 8,
            padding: 8,
            borderRadius: 14,
            background: 'var(--bg)',
            border: '1px solid var(--border)',
          }}
        >
          {combinedMessages.length === 0 ? (
            <div className="small muted" style={{ margin: 'auto', textAlign: 'center' }}>
              {isAr ? 'لا توجد رسائل بعد. ابدأ المحادثة!' : 'No messages yet. Say hello!'}
            </div>
          ) : (
            combinedMessages.map((m) => {
              const mine = m.senderId === currentUid;
              const isPending = m.id.startsWith('opt_');
              return (
                <div
                  key={m.id}
                  style={{
                    alignSelf: mine ? 'flex-end' : 'flex-start',
                    maxWidth: '82%',
                    padding: '9px 13px',
                    borderRadius: 14,
                    background: mine ? 'var(--accent)' : 'var(--elevated)',
                    border: mine ? 'none' : '1px solid var(--border)',
                    borderInlineStart: mine ? undefined : '3px solid var(--azure)',
                    color: mine ? '#fff' : 'var(--text)',
                    fontSize: 14,
                    opacity: isPending ? 0.72 : 1,
                    transition: 'opacity 180ms ease',
                  }}
                >
                  <div style={{ wordBreak: 'break-word' }}>{m.text}</div>
                </div>
              );
            })
          )}
          <div ref={endRef} />
        </div>

        <form className="row" onSubmit={handleSend}>
          <input
            className="input"
            value={text}
            onChange={(e) => setText(e.target.value)}
            placeholder={isAr ? 'اكتب رسالتك...' : 'Type a message...'}
            maxLength={500}
          />
          <button className="btn-primary" type="submit" disabled={sending || !text.trim()}>
            <Send size={18} />
          </button>
        </form>
      </div>
    </div>
  );
}
