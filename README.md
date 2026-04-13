# 🚀 Currency Quote Aggregator

### Agregador de Cotações com Comparação de Performance (Bloqueante vs Reativo)

---

## 📌 Sobre o Projeto

O **Currency Quote Aggregator** é um projeto focado em demonstrar, de forma prática e mensurável, o impacto da **programação reativa** em cenários reais de integração com APIs externas.

A aplicação realiza múltiplas chamadas para uma API de cotações de moedas e compara duas abordagens:

* 🔴 **Bloqueante (RestTemplate)** — execução sequencial
* 🔵 **Reativa (WebClient + Reactor)** — execução paralela e não bloqueante

O sistema retorna a **melhor cotação disponível**, além de métricas de tempo para análise de performance.
 
---

## 📊 Resultado Real (Benchmark)

```text
📊 RESULTADO DA COMPARAÇÃO:
   Bloqueante Sequencial: 1558ms - 6.762478245
   Reativo Zip:           1017ms - 6.762478245
   Melhoria:              34,7% mais rápido
   Recomendação:          📊 WebClient tem vantagem significativa
```

---

## 🧠 O Que Está Sendo Demonstrado

* Diferença entre **I/O bloqueante vs não bloqueante**
* Execução **sequencial vs paralela**
* Uso de **Mono.zip para orquestração concorrente**
* Redução de latência em integrações externas
* Melhor uso de recursos (threads)

---

## 🏗️ Arquitetura

```mermaid
flowchart LR
    Client[Cliente HTTP]

    Controller[QuoteController]

    Blocking[RestTemplate Service<br/>Bloqueante]
    Reactive[WebClient Service<br/>Reativo]

    API[FxRatesAPI]

    Client --> Controller
    Controller --> Blocking
    Controller --> Reactive
    Blocking --> API
    Reactive --> API
```

---

## 🔄 Comparação de Fluxo

### 🔴 Bloqueante (Sequencial)

```mermaid
sequenceDiagram
    participant App
    participant API

    App->>API: USD → BRL
    API-->>App: resposta

    App->>API: EUR → BRL
    API-->>App: resposta

    App->>API: GBP → BRL
    API-->>App: resposta
```

✔ Cada chamada espera a anterior terminar
❌ Alto tempo total acumulado

---

### 🔵 Reativo (Paralelo)

```mermaid
sequenceDiagram
    participant App
    participant API

    par Chamadas simultâneas
        App->>API: USD → BRL
        App->>API: EUR → BRL
        App->>API: GBP → BRL
    end

    API-->>App: respostas assíncronas
```

✔ Execução concorrente
✔ Tempo total = chamada mais lenta
✔ Melhor escalabilidade

---

## ⚡ Fluxo Reativo Interno

```mermaid
flowchart LR
    A[Início] --> B[Criar Monos]
    B --> C[Mono.zip]
    C --> D[Executar em paralelo]
    D --> E[Combinar resultados]
    E --> F[Retornar resposta]
    C -->|Erro| G[Fallback]
```

---

## 🧩 Padrão Utilizado

```java
Mono.zip(call1, call2, call3)
    .timeout(Duration.ofSeconds(10))
    .map(this::aggregate)
    .onErrorResume(this::fallback);
```

---

## 📌 Conclusão Técnica

* O ganho de **34,7%** não vem de “mais threads”, mas de **não bloquear threads**
* O modelo reativo utiliza **event loop (Netty)** ao invés de thread por requisição
* Em escala, a diferença cresce exponencialmente

Esse padrão é essencial em sistemas como:

* Gateways de APIs (BFF)
* Agregadores de preços
* Sistemas de cotação (frete, seguros)
* Microsserviços com múltiplas dependências externas

---

## ⚖️ Resumo Estratégico

| Cenário                        | Melhor abordagem |
| ------------------------------ | ---------------- |
| Poucas chamadas simples        | Bloqueante       |
| Múltiplas integrações externas | **Reativo**      |
| Alta concorrência              | **Reativo**      |
| Baixa latência é crítica       | **Reativo**      |

---
 
