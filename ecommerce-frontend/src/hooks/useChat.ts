import { useEffect, useRef, useState, useCallback } from 'react'
import { Client } from '@stomp/stompjs'
import * as SockJS from 'sockjs-client'
import { useAuthStore } from '../store/authStore'

export interface Message {
  id: string
  conversationId: string
  sender: {
    id: string
    firstName: string
    lastName: string
    avatarUrl: string | null
    role: string
  }
  content: string
  messageType: 'TEXT' | 'IMAGE' | 'FILE' | 'SYSTEM'
  fileUrl?: string | null
  fileName?: string | null
  isRead: boolean
  createdAt: string
}

/**
 * Hook pour gérer la messagerie temps réel via WebSockets (STOMP).
 * Permet de s'abonner à une conversation spécifique ou aux notifications globales.
 */
export function useChat(conversationId?: string) {
  const { accessToken } = useAuthStore()
  const [messages, setMessages] = useState<Message[]>([])
  const [connected, setConnected] = useState(false)
  const stompClientRef = useRef<Client | null>(null)

  const connect = useCallback(() => {
    if (!accessToken) return

    const client = new Client({
      webSocketFactory: () => {
        const Socket = (SockJS as any).default || SockJS
        return new Socket('/api/ws')
      },
      connectHeaders: {
        Authorization: `Bearer ${accessToken}`,
      },
      debug: (str) => {
        // console.log(str)
      },
      reconnectDelay: 5000,
      heartbeatIncoming: 4000,
      heartbeatOutgoing: 4000,
    })

    client.onConnect = () => {
      setConnected(true)
      
      // Abonnement aux messages de la conversation spécifique
      if (conversationId) {
        client.subscribe(`/topic/conversation/${conversationId}`, (message) => {
          const newMessage = JSON.parse(message.body)
          setMessages((prev) => {
            // Éviter les doublons (si le message vient d'être envoyé par nous-mêmes et re-reçu)
            if (prev.find((m) => m.id === newMessage.id)) return prev
            return [...prev, newMessage]
          })
        })

        // Abonnement aux accusés de lecture
        client.subscribe(`/topic/conversation/${conversationId}/read`, (msg) => {
          const event = JSON.parse(msg.body)
          setMessages((prev) => 
            prev.map(m => m.sender.id !== event.readerId ? { ...m, isRead: true } : m)
          )
        })
      }

      // Notifications globales pour les agents (nouvelles conversations)
      client.subscribe('/topic/agents/new-conversation', (msg) => {
        // Géré au besoin dans la liste des conversations
      })
    }

    client.onDisconnect = () => {
      setConnected(false)
    }

    client.onStompError = (frame) => {
      console.error('STOMP Error:', frame.headers['message'])
    }

    client.activate()
    stompClientRef.current = client
  }, [accessToken, conversationId])

  const disconnect = useCallback(() => {
    if (stompClientRef.current) {
      stompClientRef.current.deactivate()
      stompClientRef.current = null
    }
  }, [])

  useEffect(() => {
    connect()
    return () => disconnect()
  }, [connect, disconnect])

  return {
    messages,
    setMessages,
    connected,
  }
}
