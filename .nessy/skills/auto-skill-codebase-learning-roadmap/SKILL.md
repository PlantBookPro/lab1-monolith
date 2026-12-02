---
name: codebase-learning-roadmap
description: Create a structured vertical-slice learning roadmap for a DDD codebase, split across team members with cross-cutting sync points
source: auto-skill
extracted_at: '2026-10-08T11:35:09.817Z'
---

# Codebase Learning Roadmap

## Goal
Create a structured learning plan for a team to understand a new codebase through vertical slices (domain → logic → infrastructure), rather than horizontal layers (all domain, then all logic, etc.).

## Procedure

### Step 1: Explore the codebase structure

1. List top-level files and directories
2. Read `README.md` for project overview
3. Read `pom.xml` / `package.json` / equivalent for tech stack
4. List the main source directory recursively (2-3 levels deep)
5. Identify bounded contexts / modules / packages
6. Read architecture docs if available (context map, ADRs, etc.)

### Step 2: Map classes by role

For each module/context, identify:
- **Domain**: aggregates, value objects, enums, domain ports (interfaces)
- **Application**: use cases, services, facades
- **Infrastructure (in)**: controllers, CLI commands, schedulers
- **Infrastructure (out)**: adapters, persistence, external integrations
- **API/Contracts**: public interfaces for cross-module communication
- **Config**: wiring, beans, configuration properties

### Step 3: Define vertical-slice scenarios

Group related classes into **end-to-end scenarios** that span domain → logic → infrastructure. Each scenario should represent a real user flow or system capability.

For each scenario:
- Start with the simplest (e.g., user registration)
- Progress to the most complex (e.g., tournament lifecycle with voting)
- Mark star-rating for complexity: ⭐ = important, ⭐⭐ = most complex

### Step 4: Split across team members

If multiple people are learning:
- Divide scenarios into **tracks** so each person gets a complete vertical slice (not just one layer)
- Ensure tracks have roughly equal complexity
- Define **sync points** — cross-cutting topics where all members meet to discuss

### Step 5: Define sync points

Identify cross-cutting topics that require all members:
- Event flows between contexts (e.g., `PlantSubmittedEvent` → moderation)
- Shared algorithms (e.g., voting deltas, elimination)
- Cross-context queries (e.g., feed aggregating from multiple contexts)
- Architecture decisions (e.g., ACL pattern, HMAC cursors)

For each sync point, specify:
- Which classes each member should have studied
- The key question to discuss
- Estimated duration

### Step 7: Add explanatory code comments

After the roadmap is approved, annotate key files with comments that explain **what** and **why** — not just **what the code does**.

**Important:** Always `read_file` before `edit` — overwriting replaces every byte, so any unseen bytes would be discarded. Verify the file exists and read its current content first.

### Iterative deepening during exploration

Don't try to read everything at once. Use iterative deepening:
1. First pass: list directories, read README, pom.xml, docker-compose.yml — get the high-level picture
2. Second pass: based on findings, read key files in specific contexts (start with upstream contexts first)
3. Third pass: read the remaining files needed for the roadmap
4. Final pass: read files for annotation (the ones the user will study first)

This prevents wasting time reading files that won't be in the roadmap.

### Practical workflow

1. **Explore** → list directories, read key files, identify bounded contexts
2. **Map** → for each context, identify domain/application/infrastructure classes
3. **Draft roadmap** → create markdown files per team member, save to `docs/`
4. **User approves** → wait for confirmation before annotating code
5. **Annotate** → add comments to each file, working through the roadmap steps in order
6. **Verify** → compile/build to ensure comments didn't break anything

### Comment depth levels (ask the user to choose)

| Level | Coverage |
|---|---|
| **Домен + Application + Контроллеры (полный)** | Aggregates, services, controllers — max context |
| **Домен + Application** | Aggregates + services, no controllers |
| **Только доменные модели** | Aggregates only, 1-2 comments per key field/method |

### What to annotate

**Domain models (aggregates):**
- Class-level: purpose, lifecycle, key invariants, state machine transitions
- Fields: what each field represents (not just the type)
- Key methods: when they're called, what they guarantee, what exceptions they throw

**Application services:**
- Class-level: the scenario it handles, why it exists in this layer
- Methods: the flow (step 1 → step 2 → step 3), error handling strategy

**Controllers:**
- Class-level: endpoint purpose, auth model, key HTTP behaviors
- Methods: parameters, response format, domain purpose

**Infrastructure adapters:**
- Class-level: what external system it talks to, why it's structured this way
- Methods: key transformations, error mapping

### Comment style

- Write in the user's language (Русский by default, or user's preference)
- Explain **why**, not just **what** — e.g., "почему backoff экспоненциальный" not just "вычисляет backoff"
- Reference architecture concepts: DDD, ACL, CQRS, event-driven, etc.
- Link to related files: "слушатель слушает событие из plants"

## Step 8: Output format

Create one markdown file per team member with:
- **Goal** for their track
- **Steps** with layers (Domain → Application → Infrastructure)
- **Key question** for each step
- **Summary diagram** at the end

Create a sync points document with:
- Scenario description
- Classes each member studies
- Key discussion question
- Duration

Create annotated code files with:
- Class-level comments explaining purpose and architecture role
- Field-level comments for key domain fields
- Method-level comments for critical flows and error handling

## Example structure

```
Track A: Input data (identity + media + plants)
  Step A1: User registration
    Domain → User.java
    Application → MyProfileService.java
    Infrastructure → MeController.java
    Key question: How does X-Demo-User-Id become CurrentActor?

Track B: Game logic (tournaments)
  Step B1: Tournament creation
    Domain → Tournament.java
    Application → TournamentAdministrationService.java
    Infrastructure → TournamentController.java

Sync 1: Plants ↔ Moderation
  A studies: PlantSubmittedEvent
  C studies: PlantSubmittedHandler
  Question: How does the event flow trigger moderation?
```

## When to use

- Onboarding a team to a new codebase
- Preparing for a code review rotation
- Pair programming setup where each person owns a vertical slice
- Knowledge sharing sessions about a complex system

## Anti-patterns to avoid

- ❌ Don't assign all domain files to one person, all controllers to another
- ❌ Don't create more than 4 tracks — coordination overhead grows
- ❌ Don't skip sync points — vertical slices create silos without them
- ❌ Don't estimate less than 2-2.5 hours per track — depth matters
