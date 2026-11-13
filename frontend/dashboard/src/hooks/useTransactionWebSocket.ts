import { useEffect, useRef } from 'react';
import { Client } from '@stomp/stompjs';
import SockJS from 'sockjs-client';
import { useQueryClient } from '@tanstack/react-query';
import { useDispatch, useSelector } from 'react-redux';
import { RootState } from '../store';
import { addLiveEvent, setWsConnected } from '../store/ledgerSlice';
import { RealtimeTransferEvent } from '../types';

export const useTransactionWebSocket = () => {
  const dispatch = useDispatch();
  const queryClient = useQueryClient();
  const stompClientRef = useRef<Client | null>(null);
  const selectedAccountId = useSelector((state: RootState) => state.ledger.selectedAccountId);

  useEffect(() => {
    const wsUrl = import.meta.env.VITE_WS_URL || 'http://localhost:8080/ws';

    const client = new Client({
      webSocketFactory: () => new SockJS(wsUrl),
      reconnectDelay: 5000,
      heartbeatIncoming: 10000,
      heartbeatOutgoing: 10000,
      debug: (str) => {
        if (import.meta.env.DEV) {
          console.debug('[STOMP]:', str);
        }
      },
      onConnect: () => {
        console.log('[STOMP] Connected to Banking WebSocket Broker');
        dispatch(setWsConnected(true));

        // 1. Subscribe to global transaction stream
        client.subscribe('/topic/transactions', (message) => {
          try {
            const event: RealtimeTransferEvent = JSON.parse(message.body);
            dispatch(addLiveEvent(event));

            // Instant cache invalidation for TanStack Query
            queryClient.invalidateQueries({ queryKey: ['accounts'] });
            queryClient.invalidateQueries({ queryKey: ['audit-logs'] });
            queryClient.invalidateQueries({ queryKey: ['ledger-integrity'] });
          } catch (err) {
            console.error('[STOMP] Failed to parse transaction message:', err);
          }
        });

        // 2. Subscribe to selected account stream if active
        if (selectedAccountId) {
          client.subscribe(`/topic/accounts/${selectedAccountId}/transactions`, (message) => {
            try {
              const event: RealtimeTransferEvent = JSON.parse(message.body);
              queryClient.invalidateQueries({ queryKey: ['account', selectedAccountId] });
              dispatch(addLiveEvent(event));
            } catch (err) {
              console.error('[STOMP] Failed to parse account message:', err);
            }
          });
        }
      },
      onDisconnect: () => {
        console.warn('[STOMP] Disconnected from WebSocket Broker');
        dispatch(setWsConnected(false));
      },
      onStompError: (frame) => {
        console.error('[STOMP] Broker reported error:', frame.headers['message'], frame.body);
      },
    });

    client.activate();
    stompClientRef.current = client;

    return () => {
      if (stompClientRef.current) {
        stompClientRef.current.deactivate();
        dispatch(setWsConnected(false));
      }
    };
  }, [dispatch, queryClient, selectedAccountId]);

  return { isConnected: useSelector((state: RootState) => state.ledger.wsConnected) };
};
