import React, { useState, useRef, useEffect, useCallback } from 'react';
import { useChat } from '../../hooks/useChat';
import type { Message } from '../../types/messaging';

interface ChatWindowProps {
  conversationId  : string;
  currentUserId   : string;
  currentUserName : string;
  partnerName     : string;
  token           : string;
  onClose?        : () => void;
}

export function ChatWindow({
  conversationId, currentUserId, currentUserName,
  partnerName, token, onClose,
}: ChatWindowProps) {
  const [input, setInput]           = useState('');
  const [isMinimized, setMinimized] = useState(false);
  const bottomRef                   = useRef<HTMLDivElement>(null);
  const fileInputRef                = useRef<HTMLInputElement>(null);
  const typingTimeoutRef            = useRef<ReturnType<typeof setTimeout>>();

  const {
    messages, isConnected, isLoading,
    partnerTyping, hasMore,
    sendMessage, sendFile, setTyping, loadMore,
  } = useChat({ token, conversationId, currentUserId });

  // Scroll vers le bas à chaque nouveau message
  useEffect(() => {
    if (!isMinimized) {
      bottomRef.current?.scrollIntoView({ behavior: 'smooth' });
    }
  }, [messages, isMinimized]);

  const handleSend = useCallback(() => {
    if (!input.trim()) return;
    sendMessage(input);
    setInput('');
    clearTimeout(typingTimeoutRef.current);
    setTyping(false);
  }, [input, sendMessage, setTyping]);

  const handleKeyDown = (e: React.KeyboardEvent) => {
    if (e.key === 'Enter' && !e.shiftKey) {
      e.preventDefault();
      handleSend();
    }
  };

  const handleInputChange = (e: React.ChangeEvent<HTMLTextAreaElement>) => {
    setInput(e.target.value);
    setTyping(true);
    clearTimeout(typingTimeoutRef.current);
    typingTimeoutRef.current = setTimeout(() => setTyping(false), 2000);
  };

  const handleFileChange = async (e: React.ChangeEvent<HTMLInputElement>) => {
    const file = e.target.files?.[0];
    if (!file) return;
    await sendFile(file);
    e.target.value = '';
  };

  const formatTime = (isoDate: string) =>
    new Date(isoDate).toLocaleTimeString('fr', { hour: '2-digit', minute: '2-digit' });

  const isOwn = (msg: Message) => msg.sender.id === currentUserId;

  return (
    <div className="chat-window">
      {/* ---- Header ---- */}
      <div className="chat-header" onClick={() => setMinimized(m => !m)}>
        <div className="chat-header-info">
          <div className={`status-dot ${isConnected ? 'online' : 'offline'}`} />
          <span className="partner-name">{partnerName}</span>
          {partnerTyping && <span className="typing-label">écrit...</span>}
        </div>
        <div className="chat-header-actions">
          <button className="icon-btn" onClick={e => { e.stopPropagation(); setMinimized(m => !m); }}>
            {isMinimized ? '▲' : '▼'}
          </button>
          {onClose && (
            <button className="icon-btn" onClick={e => { e.stopPropagation(); onClose(); }}>✕</button>
          )}
        </div>
      </div>

      {/* ---- Corps du chat ---- */}
      {!isMinimized && (
        <>
          <div className="chat-messages">
            {/* Bouton charger plus */}
            {hasMore && (
              <button className="load-more-btn" onClick={loadMore} disabled={isLoading}>
                {isLoading ? 'Chargement...' : '↑ Messages précédents'}
              </button>
            )}

            {messages.map(msg => (
              <div key={msg.id} className={`message-row ${isOwn(msg) ? 'own' : 'other'}`}>
                {/* Avatar (partenaire seulement) */}
                {!isOwn(msg) && (
                  <div className="avatar">
                    {msg.sender.avatarUrl
                      ? <img src={msg.sender.avatarUrl} alt="" />
                      : <span>{msg.sender.firstName[0]}</span>}
                  </div>
                )}

                <div className="message-bubble-wrap">
                  {/* Nom expéditeur (messages du partenaire) */}
                  {!isOwn(msg) && msg.messageType !== 'SYSTEM' && (
                    <span className="sender-name">{msg.sender.firstName}</span>
                  )}

                  {/* Bulle de message */}
                  {msg.messageType === 'SYSTEM' ? (
                    <div className="message-system">{msg.content}</div>
                  ) : (
                    <div className={`message-bubble ${isOwn(msg) ? 'own' : 'other'}`}>
                      {msg.messageType === 'TEXT' && (
                        <p className="message-text">{msg.content}</p>
                      )}
                      {msg.messageType === 'IMAGE' && msg.fileUrl && (
                        <img
                          src={msg.fileUrl}
                          alt="image"
                          className="message-image"
                          onClick={() => window.open(msg.fileUrl!, '_blank')}
                        />
                      )}
                      {msg.messageType === 'FILE' && msg.fileUrl && (
                        <a href={msg.fileUrl} target="_blank" rel="noreferrer" className="message-file">
                          📎 {msg.fileName || 'Fichier'}
                        </a>
                      )}
                      <div className="message-meta">
                        <span className="message-time">{formatTime(msg.createdAt)}</span>
                        {isOwn(msg) && (
                          <span className="read-receipt">{msg.isRead ? '✓✓' : '✓'}</span>
                        )}
                      </div>
                    </div>
                  )}
                </div>
              </div>
            ))}

            {/* Indicateur de frappe */}
            {partnerTyping && (
              <div className="message-row other">
                <div className="avatar"><span>...</span></div>
                <div className="typing-bubble">
                  <span /><span /><span />
                </div>
              </div>
            )}

            <div ref={bottomRef} />
          </div>

          {/* ---- Zone de saisie ---- */}
          <div className="chat-input-area">
            <button
              className="attach-btn"
              onClick={() => fileInputRef.current?.click()}
              title="Joindre un fichier"
            >
              📎
            </button>
            <input
              ref={fileInputRef}
              type="file"
              accept="image/*,.pdf,.doc,.docx"
              style={{ display: 'none' }}
              onChange={handleFileChange}
            />
            <textarea
              className="chat-textarea"
              placeholder={`Message à ${partnerName}...`}
              value={input}
              onChange={handleInputChange}
              onKeyDown={handleKeyDown}
              rows={1}
              disabled={!isConnected}
            />
            <button
              className={`send-btn ${input.trim() ? 'active' : ''}`}
              onClick={handleSend}
              disabled={!input.trim() || !isConnected}
            >
              ➤
            </button>
          </div>

          {!isConnected && (
            <div className="connection-banner">
              Reconnexion en cours...
            </div>
          )}
        </>
      )}
    </div>
  );
}
