import { api } from './api';

export interface PaymentIntentResponse {
  clientSecret    : string;
  paymentIntentId : string;
  amount          : number;
  currency        : string;
  status          : string;
  orderId         : string;
  orderNumber     : string;
}

export const paymentApi = {
  // Créer un PaymentIntent
  createIntent: async (orderId: string): Promise<PaymentIntentResponse> => {
    const { data } = await api.post('/payments/intent', { orderId });
    return data.data;
  },

  // Confirmer paiement cash (caissier)
  confirmCash: async (orderId: string) => {
    const { data } = await api.post(`/payments/cash/${orderId}`);
    return data.data;
  },

  // Historique paiements d'une commande
  getOrderPayments: async (orderId: string) => {
    const { data } = await api.get(`/payments/order/${orderId}`);
    return data.data;
  },

  // Rembourser
  refund: async (orderId: string, amount?: number, reason?: string) => {
    const { data } = await api.post(`/payments/refund/${orderId}`, null, {
      params: { amount, reason },
    });
    return data.data;
  },
};
