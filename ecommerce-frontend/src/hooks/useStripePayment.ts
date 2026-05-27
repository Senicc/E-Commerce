import { useState, useCallback } from 'react';
import { loadStripe, Stripe, StripeElements } from '@stripe/stripe-js';
import { paymentApi } from '../services/paymentApi';

const stripePromise = loadStripe(import.meta.env.VITE_STRIPE_PUBLISHABLE_KEY || '');

type PaymentStatus = 'idle' | 'loading' | 'requires_action' | 'succeeded' | 'failed';

interface UseStripePaymentReturn {
  status       : PaymentStatus;
  errorMessage : string | null;
  clientSecret : string | null;
  stripe       : Stripe | null;
  initPayment  : (orderId: string) => Promise<void>;
  confirmCard  : (elements: StripeElements) => Promise<boolean>;
  reset        : () => void;
}

export function useStripePayment(): UseStripePaymentReturn {
  const [status,       setStatus]       = useState<PaymentStatus>('idle');
  const [errorMessage, setErrorMessage] = useState<string | null>(null);
  const [clientSecret, setClientSecret] = useState<string | null>(null);
  const [stripe,       setStripe]       = useState<Stripe | null>(null);

  // ---- Étape 1 : créer le PaymentIntent côté backend ----
  const initPayment = useCallback(async (orderId: string) => {
    setStatus('loading');
    setErrorMessage(null);
    try {
      const response = await paymentApi.createIntent(orderId);
      setClientSecret(response.clientSecret);
      setStripe(await stripePromise);
      setStatus('requires_action');
    } catch (err: any) {
      setStatus('failed');
      setErrorMessage(err?.response?.data?.message || 'Impossible d\'initier le paiement');
    }
  }, []);

  // ---- Étape 2 : confirmer le paiement avec la carte ----
  const confirmCard = useCallback(async (elements: StripeElements): Promise<boolean> => {
    if (!stripe || !clientSecret) return false;
    setStatus('loading');
    setErrorMessage(null);

    const { error, paymentIntent } = await stripe.confirmPayment({
      elements,
      confirmParams: {
        return_url: `${window.location.origin}/orders/confirmation`,
      },
      redirect: 'if_required',   // pas de redirection si le paiement réussit en ligne
    });

    if (error) {
      setStatus('failed');
      setErrorMessage(error.message || 'Paiement refusé');
      return false;
    }

    if (paymentIntent?.status === 'succeeded') {
      setStatus('succeeded');
      return true;
    }

    // 3D Secure ou autre action requise → Stripe gère automatiquement
    setStatus('requires_action');
    return false;
  }, [stripe, clientSecret]);

  const reset = useCallback(() => {
    setStatus('idle');
    setErrorMessage(null);
    setClientSecret(null);
  }, []);

  return { status, errorMessage, clientSecret, stripe, initPayment, confirmCard, reset };
}
