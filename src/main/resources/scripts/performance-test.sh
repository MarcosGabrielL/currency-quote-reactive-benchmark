#!/bin/bash

echo "========================================="
echo "🧪 TESTE DE PERFORMANCE - Currency Quote"
echo "========================================="

URL="http://localhost:8080/api/v1/quotes"
CURRENCY="BRL"
ITERATIONS=5

echo ""
echo "📊 Testando $ITERATIONS requisições para $CURRENCY"
echo ""

# Teste Bloqueante Sequencial
echo "🔴 BLOQUEANTE SEQUENCIAL:"
total=0
for i in $(seq 1 $ITERATIONS); do
    time=$(curl -s -o /dev/null -w '%{time_total}' "$URL/blocking/sequential/$CURRENCY")
    echo "  Requisição $i: ${time}s"
    total=$(echo "$total + $time" | bc)
done
avg=$(echo "scale=3; $total / $ITERATIONS" | bc)
echo "  MÉDIA: ${avg}s"
echo ""

# Teste Reativo Zip
echo "🔵 REATIVO ZIP:"
total=0
for i in $(seq 1 $ITERATIONS); do
    time=$(curl -s -o /dev/null -w '%{time_total}' "$URL/reactive/$CURRENCY")
    echo "  Requisição $i: ${time}s"
    total=$(echo "$total + $time" | bc)
done
avg=$(echo "scale=3; $total / $ITERATIONS" | bc)
echo "  MÉDIA: ${avg}s"
echo ""

echo "✅ Teste concluído!"