#!/bin/bash
# =============================================================
# start-dev.sh — Démarrage complet en développement local
# Usage : chmod +x start-dev.sh && ./start-dev.sh
# =============================================================

set -e

RED='\033[0;31m'
GREEN='\033[0;32m'
YELLOW='\033[1;33m'
BLUE='\033[0;34m'
NC='\033[0m'

log()  { echo -e "${BLUE}[INFO]${NC} $1"; }
ok()   { echo -e "${GREEN}[OK]${NC} $1"; }
warn() { echo -e "${YELLOW}[WARN]${NC} $1"; }
err()  { echo -e "${RED}[ERROR]${NC} $1"; exit 1; }

echo ""
echo -e "${BLUE}==============================${NC}"
echo -e "${BLUE}  E-Commerce MG — Démarrage  ${NC}"
echo -e "${BLUE}==============================${NC}"
echo ""

# ---- Vérifier les prérequis ----
log "Vérification des prérequis..."
command -v java    >/dev/null 2>&1 || err "Java 21 non trouvé. Installez Java 21."
command -v mvn     >/dev/null 2>&1 || err "Maven non trouvé. Installez Maven 3.9+."
command -v node    >/dev/null 2>&1 || err "Node.js non trouvé. Installez Node.js 20+."
command -v docker  >/dev/null 2>&1 || err "Docker non trouvé. Installez Docker."
ok "Prérequis OK"

# ---- Démarrer les services Docker ----
log "Démarrage de PostgreSQL et Redis..."
if [ -f "docker-compose.yml" ]; then
    docker compose up -d
    log "Attente que PostgreSQL soit prêt..."
    until docker compose exec -T postgres pg_isready -U postgres >/dev/null 2>&1; do
        echo -n "."
        sleep 2
    done
    echo ""
    ok "PostgreSQL prêt"
    ok "Redis prêt"
else
    warn "docker-compose.yml non trouvé dans le répertoire courant"
fi

# ---- Vérifier le schéma SQL ----
MIGRATION_FILE="src/main/resources/db/migration/V1__init_schema.sql"
if [ ! -s "$MIGRATION_FILE" ]; then
    warn "Le fichier $MIGRATION_FILE est vide ou absent."
    warn "Copiez le contenu de ecommerce_schema.sql dans ce fichier avant de continuer."
fi

# ---- Vérifier la config JWT ----
if grep -q "ceci-est-un-secret-de-dev" src/main/resources/application.yml 2>/dev/null; then
    warn "Vous utilisez la clé JWT par défaut (OK en dev, à changer en prod)"
fi

# ---- Compiler et lancer le backend ----
log "Compilation du backend..."
mvn clean package -DskipTests -q
ok "Compilation terminée"

log "Démarrage du backend Spring Boot..."
mvn spring-boot:run -Dspring-boot.run.profiles=dev &
BACKEND_PID=$!
echo "PID backend : $BACKEND_PID"

log "Attente du démarrage du backend (max 60s)..."
for i in $(seq 1 30); do
    if curl -s http://localhost:8080/api/actuator/health >/dev/null 2>&1; then
        ok "Backend prêt sur http://localhost:8080"
        ok "Swagger UI : http://localhost:8080/api/swagger-ui.html"
        break
    fi
    echo -n "."
    sleep 2
done
echo ""

# ---- Lancer le frontend ----
if [ -d "../ecommerce-frontend" ]; then
    log "Démarrage du frontend React..."
    cd ../ecommerce-frontend

    if [ ! -f ".env" ]; then
        warn "Fichier .env non trouvé, création avec valeurs par défaut..."
        cat > .env << 'EOF'
VITE_API_URL=http://localhost:8080/api
VITE_STRIPE_PUBLISHABLE_KEY=pk_test_REMPLACER_PAR_VOTRE_CLE
EOF
        warn "Éditez .env et ajoutez votre clé Stripe publishable"
    fi

    if [ ! -d "node_modules" ]; then
        log "Installation des dépendances npm..."
        npm install -q
        ok "Dépendances installées"
    fi

    npm run dev &
    FRONTEND_PID=$!
    ok "Frontend démarré sur http://localhost:3000"
    cd ..
else
    warn "Dossier ecommerce-frontend non trouvé, frontend non démarré"
fi

echo ""
echo -e "${GREEN}======================================${NC}"
echo -e "${GREEN}  Application démarrée avec succès ! ${NC}"
echo -e "${GREEN}======================================${NC}"
echo ""
echo -e "  Frontend  : ${BLUE}http://localhost:3000${NC}"
echo -e "  Backend   : ${BLUE}http://localhost:8080/api${NC}"
echo -e "  Swagger   : ${BLUE}http://localhost:8080/api/swagger-ui.html${NC}"
echo -e "  PgAdmin   : ${BLUE}http://localhost:5050${NC} (admin@admin.com / admin)"
echo ""
echo -e "  Compte admin : admin@ecommerce.mg / Admin@1234"
echo ""
echo -e "${YELLOW}Ctrl+C pour arrêter${NC}"
echo ""

# Attendre Ctrl+C
wait
