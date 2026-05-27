# Guide d'intégration Stripe — E-Commerce

## 1. Créer un compte Stripe

1. Aller sur https://dashboard.stripe.com/register
2. Récupérer les clés dans **Developers → API keys** :
   - `STRIPE_PUBLISHABLE_KEY` → commence par `pk_test_...` (frontend)
   - `STRIPE_SECRET_KEY`      → commence par `sk_test_...` (backend)

## 2. Variables d'environnement

### Backend (application.yml / .env)
```
STRIPE_SECRET_KEY=sk_test_xxxxxxxxxxxxxxxxxxxx
STRIPE_WEBHOOK_SECRET=whsec_xxxxxxxxxxxxxxxxxxxx
```

### Frontend (.env)
```
VITE_STRIPE_PUBLISHABLE_KEY=pk_test_xxxxxxxxxxxxxxxxxxxx
VITE_API_URL=http://localhost:8080/api
```

## 3. Dépendances npm à installer (frontend)

```bash
npm install @stripe/stripe-js @stripe/react-stripe-js
```

## 4. Utilisation du composant CheckoutPayment

```tsx
import { CheckoutPayment } from './components/payment/CheckoutPayment';

function OrderPage({ order }) {
  return (
    <CheckoutPayment
      orderId={order.id}
      orderNumber={order.orderNumber}
      totalAmount={order.totalAmount}
      currency="MGA"
      onSuccess={() => navigate(`/orders/${order.id}/confirmation`)}
      onError={(msg) => toast.error(msg)}
    />
  );
}
```

## 5. Configurer les Webhooks Stripe (développement local)

### Installer Stripe CLI
```bash
# macOS
brew install stripe/stripe-cli/stripe

# Windows
scoop install stripe
```

### Écouter les webhooks en local
```bash
stripe login
stripe listen --forward-to http://localhost:8080/api/payments/webhook
```

La CLI affiche le `webhook signing secret` → le mettre dans `STRIPE_WEBHOOK_SECRET`.

## 6. Configurer les Webhooks en production

Dans le dashboard Stripe → **Developers → Webhooks → Add endpoint** :

- URL : `https://monsite.mg/api/payments/webhook`
- Événements à sélectionner :
  - `payment_intent.succeeded`
  - `payment_intent.payment_failed`
  - `payment_intent.canceled`
  - `charge.refunded`

## 7. Flux complet de paiement

```
Client : clique "Payer"
  ↓
Frontend → POST /api/payments/intent { orderId }
  ↓
Backend  → Stripe API : PaymentIntent.create()
  ↓
Backend  → Retourne { clientSecret }
  ↓
Frontend → <Elements clientSecret={...}> + <PaymentElement />
  ↓
Client  → Entre sa carte
  ↓
Frontend → stripe.confirmPayment()
  ↓
Stripe   → Traite le paiement (3DS si nécessaire)
  ↓
Stripe   → POST /api/payments/webhook (payment_intent.succeeded)
  ↓
Backend  → Met à jour Payment.status = COMPLETED
Backend  → Met à jour Order.status   = CONFIRMED
Backend  → Notifie le client via WebSocket
```

## 8. Cartes de test Stripe

| Carte                | Résultat              |
|---------------------|-----------------------|
| 4242 4242 4242 4242 | Paiement réussi       |
| 4000 0025 0000 3155 | Authentification 3DS  |
| 4000 0000 0000 9995 | Paiement refusé       |
| 4000 0000 0000 0069 | Carte expirée         |

Date expiration : n'importe quelle date future.
CVC : n'importe quels 3 chiffres.

## 9. Note sur la devise MGA (Ariary malgache)

L'Ariary malgache est une devise "zero-decimal" selon Stripe.
Cela signifie qu'on envoie le montant tel quel (sans multiplier par 100).
Ex : 50 000 MGA → on envoie 50000 à Stripe (pas 5000000).

C'est déjà géré automatiquement dans `PaymentService.toStripeAmount()`.

## 10. Sécurité importante

- Ne jamais exposer la `STRIPE_SECRET_KEY` côté frontend
- Toujours vérifier la signature webhook dans `StripeWebhookController`
- Le endpoint `/api/payments/webhook` doit être **exclu du filtre JWT**
  (Stripe ne peut pas envoyer de token Bearer)
- Ajouter dans `SecurityConfig` :
  ```java
  .requestMatchers("/payments/webhook").permitAll()
  ```
- Ajouter dans `JwtAuthFilter.shouldNotFilter()` :
  ```java
  || path.equals("/payments/webhook")
  ```
