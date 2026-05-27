import React, { useEffect, useState } from 'react';
import {
  Elements,
  PaymentElement,
  useStripe,
  useElements,
} from '@stripe/react-stripe-js';
import { loadStripe } from '@stripe/stripe-js';
import { useStripePayment } from '../../hooks/useStripePayment';

const stripePromise = loadStripe(import.meta.env.VITE_STRIPE_PUBLISHABLE_KEY || '');

// ----------------------------------------------------------------
// Props
// ----------------------------------------------------------------
interface CheckoutPaymentProps {
  orderId     : string;
  orderNumber : string;
  totalAmount : number;
  currency    : string;
  onSuccess   : () => void;
  onError?    : (msg: string) => void;
}

// ----------------------------------------------------------------
// Composant principal (wrapper Elements)
// ----------------------------------------------------------------
export function CheckoutPayment(props: CheckoutPaymentProps) {
  const { clientSecret, status, initPayment } = useStripePayment();

  useEffect(() => {
    initPayment(props.orderId);
  }, [props.orderId]);

  if (status === 'loading' || !clientSecret) {
    return (
      <div className="payment-loading">
        <div className="spinner" />
        <p>Initialisation du paiement…</p>
      </div>
    );
  }

  if (status === 'failed' && !clientSecret) {
    return (
      <div className="payment-error-box">
        Impossible d'initier le paiement. Veuillez réessayer.
      </div>
    );
  }

  return (
    <Elements
      stripe={stripePromise}
      options={{
        clientSecret,
        appearance: {
          theme: 'stripe',
          variables: {
            colorPrimary:       '#1a56db',
            colorBackground:    '#ffffff',
            colorText:          '#1f2937',
            colorDanger:        '#e5484d',
            fontFamily:         'Inter, sans-serif',
            borderRadius:       '8px',
          },
        },
      }}
    >
      <PaymentForm {...props} />
    </Elements>
  );
}

// ----------------------------------------------------------------
// Formulaire interne (accès au contexte Stripe)
// ----------------------------------------------------------------
function PaymentForm({
  orderId, orderNumber, totalAmount, currency, onSuccess, onError,
}: CheckoutPaymentProps) {
  const stripe   = useStripe();
  const elements = useElements();
  const [isProcessing, setProcessing] = useState(false);
  const [errorMsg,      setErrorMsg]  = useState<string | null>(null);
  const [succeeded,     setSucceeded] = useState(false);

  const formatAmount = (amount: number, cur: string) =>
    new Intl.NumberFormat('fr-MG', { style: 'currency', currency: cur,
      minimumFractionDigits: 0 }).format(amount);

  const handleSubmit = async (e: React.FormEvent) => {
    e.preventDefault();
    if (!stripe || !elements) return;

    setProcessing(true);
    setErrorMsg(null);

    const { error, paymentIntent } = await stripe.confirmPayment({
      elements,
      confirmParams: {
        return_url: `${window.location.origin}/orders/${orderId}/confirmation`,
      },
      redirect: 'if_required',
    });

    if (error) {
      const msg = error.message || 'Paiement refusé';
      setErrorMsg(msg);
      onError?.(msg);
      setProcessing(false);
      return;
    }

    if (paymentIntent?.status === 'succeeded') {
      setSucceeded(true);
      onSuccess();
    }

    setProcessing(false);
  };

  // ---- Succès ----
  if (succeeded) {
    return (
      <div className="payment-success">
        <div className="success-icon">✓</div>
        <h3>Paiement confirmé !</h3>
        <p>Votre commande <strong>{orderNumber}</strong> a été payée avec succès.</p>
        <p className="success-amount">{formatAmount(totalAmount, currency)}</p>
      </div>
    );
  }

  return (
    <form onSubmit={handleSubmit} className="payment-form">

      {/* Résumé commande */}
      <div className="payment-summary">
        <div className="summary-row">
          <span>Commande</span>
          <span>{orderNumber}</span>
        </div>
        <div className="summary-row total">
          <span>Total à payer</span>
          <span>{formatAmount(totalAmount, currency)}</span>
        </div>
      </div>

      {/* Élément de paiement Stripe (carte, etc.) */}
      <div className="payment-element-wrapper">
        <PaymentElement
          options={{
            layout: 'tabs',
            paymentMethodOrder: ['card'],
          }}
        />
      </div>

      {/* Message d'erreur */}
      {errorMsg && (
        <div className="payment-error" role="alert">
          {errorMsg}
        </div>
      )}

      {/* Bouton payer */}
      <button
        type="submit"
        className="pay-button"
        disabled={!stripe || isProcessing}
      >
        {isProcessing ? (
          <span className="btn-loading">
            <span className="btn-spinner" />
            Traitement en cours…
          </span>
        ) : (
          `Payer ${formatAmount(totalAmount, currency)}`
        )}
      </button>

      {/* Sécurité Stripe */}
      <div className="stripe-badge">
        <span>🔒</span>
        <span>Paiement sécurisé par Stripe</span>
      </div>
    </form>
  );
}
