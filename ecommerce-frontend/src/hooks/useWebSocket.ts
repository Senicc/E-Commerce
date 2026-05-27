import { useEffect, useRef, useState, useCallback } from 'react';
import { Client, IMessage, StompSubscription } from '@stomp/stompjs';
import SockJS from 'sockjs-client';

const WS_URL = import.meta.env.VITE_API_URL
  ? `${import.meta.env.VITE_API_URL}/ws`
  : 'http://localhost:8080/api/ws';

type MessageHandler = (message: IMessage) => void;

interface UseWebSocketReturn {
  isConnected : boolean;
  subscribe   : (destination: string, handler: MessageHandler) => () => void;
  publish     : (destination: string, body: unknown) => void;
}

export function useWebSocket(token: string | null): UseWebSocketReturn {
  const clientRef        = useRef<Client | null>(null);
  const [isConnected, setIsConnected] = useState(false);
  const pendingSubs      = useRef<Array<{ dest: string; handler: MessageHandler }>>([]);
  const activeSubs       = useRef<Map<string, StompSubscription>>(new Map());

  useEffect(() => {
    if (!token) return;

    const client = new Client({
      webSocketFactory: () => new SockJS(WS_URL),

      connectHeaders: {
        Authorization: `Bearer ${token}`,
      },

      reconnectDelay: 3000,       // reconnexion auto toutes les 3s si coupure
      heartbeatIncoming: 4000,
      heartbeatOutgoing: 4000,

      onConnect: () => {
        setIsConnected(true);
        console.log('[WS] Connecté');

        // Ré-abonner les subscriptions en attente (ex: après reconnexion)
        pendingSubs.current.forEach(({ dest, handler }) => {
          const sub = client.subscribe(dest, handler);
          activeSubs.current.set(dest, sub);
        });
        pendingSubs.current = [];
      },

      onDisconnect: () => {
        setIsConnected(false);
        activeSubs.current.clear();
        console.log('[WS] Déconnecté');
      },

      onStompError: (frame) => {
        console.error('[WS] Erreur STOMP:', frame.headers['message']);
      },
    });

    client.activate();
    clientRef.current = client;

    return () => {
      client.deactivate();
      setIsConnected(false);
    };
  }, [token]);

  // Abonnement à un topic / queue
  const subscribe = useCallback((destination: string, handler: MessageHandler) => {
    const client = clientRef.current;

    if (client?.connected) {
      const sub = client.subscribe(destination, handler);
      activeSubs.current.set(destination, sub);

      return () => {
        sub.unsubscribe();
        activeSubs.current.delete(destination);
      };
    } else {
      // Mettre en file d'attente si pas encore connecté
      pendingSubs.current.push({ dest: destination, handler });
      return () => {
        pendingSubs.current = pendingSubs.current.filter(s => s.dest !== destination);
      };
    }
  }, []);

  // Publication d'un message vers le serveur (/app/...)
  const publish = useCallback((destination: string, body: unknown) => {
    const client = clientRef.current;
    if (client?.connected) {
      client.publish({
        destination,
        body: JSON.stringify(body),
      });
    } else {
      console.warn('[WS] Impossible d\'envoyer : non connecté');
    }
  }, []);

  return { isConnected, subscribe, publish };
}
