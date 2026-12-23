<p align="center">
  <img src="frontend/public/assets/imagens/logo.png" alt="Zenix App" width="160" />
</p>

<h1 align="center">Zenix App</h1>

<p align="center">
  Sistema de gestão para barbearias — fila de atendimento, controle financeiro e planos de assinatura em um só lugar.
</p>

<p align="center">
  <img src="https://img.shields.io/badge/Java-21-orange?logo=openjdk&logoColor=white" alt="Java 21" />
  <img src="https://img.shields.io/badge/Spring%20Boot-4-6DB33F?logo=springboot&logoColor=white" alt="Spring Boot 4" />
  <img src="https://img.shields.io/badge/React-19-61DAFB?logo=react&logoColor=black" alt="React 19" />
  <img src="https://img.shields.io/badge/TypeScript-5.9-3178C6?logo=typescript&logoColor=white" alt="TypeScript" />
  <img src="https://img.shields.io/badge/MySQL-8-4479A1?logo=mysql&logoColor=white" alt="MySQL 8" />
  <img src="https://img.shields.io/badge/Vite-7-646CFF?logo=vite&logoColor=white" alt="Vite 7" />
</p>

## Sobre o projeto

Muitas barbearias ainda dependem do registro manual dos atendimentos, o que dificulta o controle financeiro e operacional e acaba prejudicando a produtividade do barbeiro. O **Zenix App** nasceu para resolver esse problema: uma plataforma que digitaliza o dia a dia da barbearia, do check-in do cliente na fila até o fechamento financeiro do mês.

Barbeiros registram os atendimentos realizados e sabem exatamente quanto estão faturando. Donos acompanham indicadores consolidados — faturamento, comissões, serviços mais prestados — e organizam a fila de espera e os planos de assinatura dos clientes, tudo em uma única unidade ou em múltiplas filiais.

## Funcionalidades principais

- **Fila de atendimento (check-in sem login)** — o cliente entra na fila de uma unidade informando telefone e serviço desejado, sem precisar de conta ou senha.
- **Registro de atendimentos** — cada barbeiro registra os serviços realizados, com valor, forma de pagamento e observações.
- **Clientes e histórico de retorno** — cadastro de clientes vinculado a telefone, com contagem de quantas vezes cada cliente retornou.
- **Planos de assinatura mensal** — clientes podem assinar planos com limite de atendimentos por mês e renovação automática na data de vencimento.
- **Múltiplas unidades/filiais** — cada unidade tem seus próprios usuários, fila e atendimentos.
- **Dashboard financeiro** — relatórios de faturamento, comissão por barbeiro e serviços mais prestados, com filtro por período.
- **Autenticação e papéis de acesso** — login via JWT (cookie httpOnly), com dois papéis: `ADMIN` (gestão completa) e `USER` (barbeiro, operação do dia a dia).

## Arquitetura

O projeto é dividido em dois módulos independentes — uma API REST em Java/Spring Boot e uma SPA em React — que se comunicam via HTTP, com autenticação baseada em cookie.

O fluxo, em resumo:

1. A **SPA React** faz as requisições para a API por HTTPS, enviando o cookie `auth_token`.
2. A **API REST** valida o token no **Spring Security** antes de liberar o recurso.
3. Os dados são persistidos no **MySQL** via **Spring Data JPA**.

```mermaid
flowchart TD
    SPA["SPA React<br/>Vite + TypeScript"]
    API["API REST<br/>/api/v2"]
    SEC["Spring Security<br/>JWT em cookie httpOnly"]
    DB[("MySQL")]

    SPA -->|"HTTPS + cookie"| API
    API --> SEC
    API -->|"Spring Data JPA"| DB
```

<details>
<summary>Ver o diagrama em texto (para leitores que não renderizam Mermaid)</summary>

```text
  Navegador
  +---------------------------+
  |  SPA React                |
  |  Vite + TypeScript        |
  +---------------------------+
               |
               |  HTTPS + cookie auth_token
               v
  Backend (Spring Boot)
  +---------------------------+
  |  API REST  /api/v2        |
  |  Spring Security + JWT    |
  +---------------------------+
               |
               |  Spring Data JPA
               v
  +---------------------------+
  |  MySQL                    |
  +---------------------------+
```

</details>

## Stack tecnológica

### Backend

| Tecnologia | Uso |
|---|---|
| Java 21 | Linguagem principal |
| Spring Boot 4 | Framework da API REST |
| Spring Data JPA | Persistência e acesso ao banco de dados |
| Spring Security | Autenticação e autorização |
| JWT (Auth0 `java-jwt`) | Geração e validação de tokens, transportados em cookie httpOnly |
| MySQL | Banco de dados relacional |
| MapStruct / ModelMapper | Mapeamento entre entidades e DTOs |
| springdoc-openapi | Documentação interativa da API (Swagger UI) |
| Maven | Build e gerenciamento de dependências |

### Frontend

| Tecnologia | Uso |
|---|---|
| React 19 | Biblioteca de UI |
| TypeScript | Tipagem estática |
| Vite | Build tool e dev server |
| React Router | Roteamento da SPA |
| Tailwind CSS | Estilização utilitária |
| shadcn/ui + Radix | Biblioteca de componentes |
| Axios | Cliente HTTP |
| Recharts | Gráficos do dashboard |

## Estrutura do repositório

```
zenix-app/
├── backend/     # API REST em Java + Spring Boot (regras de negócio, autenticação, persistência)
└── frontend/    # SPA em React + TypeScript (interface para donos, barbeiros e clientes)
```

## Como executar localmente

### Pré-requisitos

1- Docker instalado e configurado

2- Consulte as respectivas pastas, backend e frontend, para conseguir rodar a aplicação.

## Roadmap

O projeto está evoluindo o modelo de dados para suportar múltiplos tenants (barbearias distintas isoladas na mesma base), caminhando para um modelo SaaS.

## Issues
- O Frontend está paralisado e pode não responder conforme esperado e apresentar erros. Estou trabalhando na API, para depois resolver os problemas do frontend.
