<div align="center">

# 🌮 French Tacos: Karta e Besnikërisë

**9 porosi. E dhjeta falas.**

Karta e letrës, e kthyer në një kartë dixhitale që hapet nga një kod QR.<br/>
Pa aplikacion për të instaluar, pa fjalëkalim për të mbajtur mend.

[![CI](https://github.com/seadmustafa/FrenchTacos/actions/workflows/ci.yml/badge.svg)](https://github.com/seadmustafa/FrenchTacos/actions/workflows/ci.yml)

![Java](https://img.shields.io/badge/Java-21-E85021?logo=openjdk&logoColor=white)
![Spring Boot](https://img.shields.io/badge/Spring%20Boot-4.2-6DB33F?logo=springboot&logoColor=white)
![Spring Security](https://img.shields.io/badge/Spring%20Security-7-6DB33F?logo=springsecurity&logoColor=white)
![Hibernate](https://img.shields.io/badge/JPA-Hibernate-59666C?logo=hibernate&logoColor=white)
![Lombok](https://img.shields.io/badge/Lombok-1.18-BC2031)
![PostgreSQL](https://img.shields.io/badge/PostgreSQL-18-4169E1?logo=postgresql&logoColor=white)
![Flyway](https://img.shields.io/badge/Flyway-migrime-CC0200?logo=flyway&logoColor=white)
![OpenAPI](https://img.shields.io/badge/OpenAPI-3.1-6BA539?logo=openapiinitiative&logoColor=white)
![Swagger](https://img.shields.io/badge/Swagger%20UI-gati-85EA2D?logo=swagger&logoColor=black)

![React](https://img.shields.io/badge/React-19-61DAFB?logo=react&logoColor=black)
![TypeScript](https://img.shields.io/badge/TypeScript-7-3178C6?logo=typescript&logoColor=white)
![Vite](https://img.shields.io/badge/Vite-8-646CFF?logo=vite&logoColor=white)
![TanStack Query](https://img.shields.io/badge/TanStack%20Query-5-FF4154?logo=reactquery&logoColor=white)
![Docker](https://img.shields.io/badge/Docker-Compose-2496ED?logo=docker&logoColor=white)
![nginx](https://img.shields.io/badge/nginx-1.29-009639?logo=nginx&logoColor=white)
![Testcontainers](https://img.shields.io/badge/Testcontainers-2-291A3F)
![Playwright](https://img.shields.io/badge/Playwright-e2e-2EAD33)

</div>

<img src="docs/images/klienti-1.png" alt="Mirëseardhja, regjistrimi, kodi me email dhe karta e klientit" />

## Përmbajtja

- [Pse ekziston](#pse-ekziston)
- [Instalimi në kompjuter](#instalimi-në-kompjuter)
- [Në Windows, pa Docker](#në-windows-pa-docker)
- [Çfarë bën](#çfarë-bën)
- [Rregullat e lojës](#rregullat-e-lojës)
- [Arkitektura](#arkitektura)
- [Teknologjitë dhe arsyeja e secilës](#teknologjitë-dhe-arsyeja-e-secilës)
- [Siguria](#siguria)
- [Privatësia si veçori](#privatësia-si-veçori)
- [API](#api)
- [Zhvillimi lokal](#zhvillimi-lokal)
- [Testet](#testet)
- [Vënia në punë](#vënia-në-punë)
- [Kufijtë e njohur dhe hapat e ardhshëm](#kufijtë-e-njohur-dhe-hapat-e-ardhshëm)

## Pse ekziston

Karta e letrës humbet, laget ose mbetet në xhaketën tjetër. Lokali nuk e di kush kthehet, dhe klienti në vulën e tetë shpesh fillon nga e para.

Ky projekt e zgjidh me tri ekrane të thjeshta, një për çdo person te arka:

| Kush | Çfarë i duhet | Si e merr |
|---|---|---|
| 🧡 **Klienti** | Ta ketë kartën gjithmonë me vete | Skanon QR-në e lokalit, jep emrin dhe emailin, dhe karta hapet në shfletues |
| 🤎 **Stafi** | Të mos e mbajë radhën | Skanon, prek produktin, prek "Shto vulën" |
| 🖤 **Pronari** | Të dijë nëse karta funksionon | Hap panelin dhe sheh vizitat, kthimet dhe porositë falas |

## Instalimi në kompjuter

Aplikacioni punon në Docker Desktop, ndërsa të dhënat ruhen në PostgreSQL-in e instaluar në kompjuter, **jashtë Docker-it**. Kështu i sheh në pgAdmin dhe mbeten aty edhe nëse i fshin kontejnerët.

```mermaid
flowchart LR
    B["Shfletuesi<br/>localhost:3000"]
    subgraph docker["Docker Desktop"]
        F["frontend"]
        A["backend"]
        M["mailpit"]
    end
    subgraph pc["Windows"]
        D[("PostgreSQL<br/>localhost:5432")]
        G["pgAdmin"]
    end
    B --> F --> A
    A -->|host.docker.internal| D
    A --> M
    G --> D
```

Të duhen [Docker Desktop](https://docs.docker.com/get-docker/), Git dhe PostgreSQL me një databazë bosh, p.sh. `frenchtacos`.

### Herën e parë

```bash
git clone -b frenchtacos https://github.com/seadmustafa/FrenchTacos.git
cd FrenchTacos
copy .env.example .env
notepad .env
docker compose up --build -d
```

Në vend të `git clone` mund të shkarkosh ZIP-in e branch-it `frenchtacos`. Hape dhe ekzekuto tre rreshtat e fundit brenda dosjes ku ndodhet `docker-compose.yml`.

Te `.env` plotëso `DB_PASSWORD`, `OWNER_EMAIL`, `OWNER_PASSWORD` dhe tre rreshtat `MAIL_USERNAME`, `MAIL_PASSWORD`, `MAIL_FROM`, dhe kontrollo `DB_NAME` e `DB_USER`. Tabelat krijohen vetë në nisjen e parë. Ndërtimi i parë zgjat disa minuta.

### Çdo ditë

Hap Docker Desktop, faqja **Containers**, dhe shtyp ▶ te `french-tacos`. Për ta ndalur, shtyp ⏹. Nëse nuk e ndal vetë, niset bashkë me Docker Desktop.

| Çfarë | Adresa | Hyrja |
|---|---|---|
| Karta e klientit | http://localhost:3000 | Krijo një kartë me çfarëdo emaili |
| Emailet me kod | http://localhost:8025 | Vetëm me `MAIL_HOST=mailpit`; përndryshe kodet shkojnë në emailin e vërtetë |
| Paneli i pronarit | http://localhost:3000/paneli | `OWNER_EMAIL` dhe `OWNER_PASSWORD` nga `.env` |
| Arka | http://localhost:3000/stafi | Kodi i arkës që krijon te Paneli |
| Swagger UI | http://localhost:8080/swagger-ui.html | |

Pas një ndryshimi në kod ose `git pull`: `docker compose up --build -d`. Pas një ndryshimi te `.env`: `docker compose up -d`.

### Nëse nuk lidhet me databazën

Shiko log-un e kontejnerit `backend` në Docker Desktop.

| Mesazhi | Zgjidhja |
|---|---|
| `password authentication failed` | Kontrollo `DB_USER` dhe `DB_PASSWORD` te `.env` |
| `database "…" does not exist` | `DB_NAME` duhet të jetë saktësisht emri që sheh në pgAdmin |
| `Connection refused` | Nis shërbimin `postgresql` te Windows Services dhe kontrollo `DB_PORT` |
| `no pg_hba.conf entry` | Shto te `pg_hba.conf` rreshtin `host all all <adresa nga mesazhi>/32 scram-sha-256` dhe rinis shërbimin |
| `permission denied for schema public` | Në pgAdmin, bëje `DB_USER` pronar (Owner) të databazës |

## Në Windows, pa Docker

Për një PC ku Docker Desktop nuk punon. Duhen vetëm Windows 10 ose 11 (64-bit) dhe PostgreSQL; Java vjen brenda paketës.

1. Shkarko [FrenchTacos-Windows.zip](https://github.com/seadmustafa/FrenchTacos/releases/download/windows/FrenchTacos-Windows.zip) dhe nxirre.
2. Hap `INSTALO.cmd` dhe përgjigju pyetjeve për databazën, pronarin dhe emailin.
3. Aplikacioni hapet te http://localhost:3000 dhe niset vetë sa herë ndizet kompjuteri.

| Çfarë | Ku |
|---|---|
| Log-et e çdo dite, 60 ditët e fundit | `C:\FrenchTacos\logs` |
| Konfigurimi, vetëm për administratorin | `C:\FrenchTacos\config\application.properties` |
| Ndalja dhe rinisja | `services.msc`, shërbimi **French Tacos** |
| Version i ri | Hap `INSTALO.cmd` nga ZIP-i i ri; të dhënat ruhen |

Paketa ndërtohet dhe provohet në një Windows të vërtetë nga [GitHub Actions](.github/workflows/windows.yml) në çdo push: instalimi, rrjedha e plotë, ndezja para PostgreSQL-it dhe log-u i ditës së mëparshme.

## Çfarë bën

### Klienti

<img src="docs/images/klienti-2.png" alt="Porosia falas, historiku dhe të dhënat e mia" />

- Regjistrim me emër, email dhe kod 6-shifror. Telefoni e njeh klientin herën tjetër.
- Karta me vulat, kodin QR dhe kodin e shkurtër që lexohet me zë, p.sh. `FT-7K2Q`.
- Kur mbushen 9 vula, karta bëhet portokalli.
- Historiku, shkarkimi i të dhënave dhe fshirja e llogarisë, pa i shkruar askujt.
- Shqip, anglisht, italisht dhe spanjisht.

### Stafi

<img src="docs/images/stafi-1.png" alt="Hyrja me PIN, skanimi dhe shtimi i vulës" />

- Hyrje me emër dhe PIN, nga një telefon që pronari e ka lidhur me arkën.
- Skanim me kamerë, dritë për mjedise të errëta, ose kërkim me kod dhe email.
- Anulim brenda 2 minutave, për vulën dhe për porosinë falas.

### Pronari

<img src="docs/images/paneli-permbledhja.png" alt="Përmbledhja me treguesit, vizitat në ditë dhe produktet" />

- Vizitat, klientët që kthehen, porositë falas dhe klientët e rinj për 7, 30 ose 90 ditë.
- Lista e klientëve me emaile të fshehura, kërkim dhe eksport CSV.
- Produktet, stafi, PIN-et dhe arkat.
- Kërkesat për fshirje me afat, dhe regjistri se kush i ka parë të dhënat.

## Rregullat e lojës

Një kartë kalon vetëm nëpër këto gjendje. Të gjitha rregullat jetojnë në një klasë, [`StampService`](backend/src/main/java/al/frenchtacos/loyalty/visit/StampService.java).

```mermaid
stateDiagram-v2
    direction LR
    [*] --> Mbledh: regjistrim, 0 vula
    Mbledh --> Mbledh: porosi me pagesë, +1 vulë
    Mbledh --> Plot: vula e nëntë
    Plot --> Plot: "Jo sot", vizitë pa vulë
    Plot --> Mbledh: porosia falas, 0 vula
```

1. Çdo porosi me pagesë jep një vulë. Me 9 vula, porosia e dhjetë është falas.
2. Klienti mund ta lërë dhuratën për herën tjetër. Vizita regjistrohet, por karta e plotë nuk shton vula të reja.
3. Anulohet vetëm vizita e fundit e kartës, brenda 2 minutave, nga e njëjta arkë.
4. Një prekje e dyfishtë ose një riprovim rrjeti nuk shton kurrë dy vula: çdo porosi mban një `requestId` unik.
5. Dy arka që prekin njëkohësisht të njëjtën kartë presin njëra-tjetrën, sepse rreshti i klientit bllokohet gjatë ndryshimit.

## Arkitektura

Një **monolit modular**: një aplikacion Spring Boot, i ndarë sipas fushave të biznesit. Një lokal nuk ka nevojë për mikrosherbime, dhe një person duhet të mund ta mbajë gjithë sistemin në kokë.

### Pamja e përgjithshme

```mermaid
flowchart LR
    K["🧡 Klienti<br/>telefon"]
    S["🤎 Stafi<br/>telefoni i arkës"]
    P["🖤 Pronari<br/>kompjuter"]

    subgraph docker["Docker Compose"]
        N["nginx<br/>React SPA + proxy /api"]
        A["Spring Boot 4<br/>REST API"]
        M["SMTP<br/>Mailpit në zhvillim"]
    end
    D[("PostgreSQL<br/>jashtë Docker-it")]

    K & S & P -->|HTTPS| N
    N -->|/api| A
    A -->|JPA dhe SQL| D
    A -->|kodi 6-shifror| M
    M -.->|email| K
```

Frontend-i dhe API-ja ndajnë të njëjtën origjinë. Kjo heq nevojën për CORS dhe lejon cookie `SameSite=Strict`.

### Modulet e backend-it

```mermaid
flowchart TB
    subgraph api["al.frenchtacos.loyalty"]
        customer["<b>customer</b><br/>hyrja me kod, karta, profili"]
        staff["<b>staff</b><br/>arkat, PIN, skanimi"]
        owner["<b>owner</b><br/>paneli, raportet, cilësimet"]
        visit["<b>visit</b><br/>vulat, dhuratat, produktet"]
        privacy["<b>privacy</b><br/>fshirja, afatet, regjistri i aksesit"]
        session["<b>session</b><br/>një cookie për çdo rol"]
        mail["<b>mail</b><br/>emailet në 4 gjuhë"]
    end
    staff --> visit
    staff --> session
    customer --> session
    customer --> mail
    customer --> privacy
    owner --> privacy
    owner --> visit
    owner --> staff
```

### Nga skanimi te vula

```mermaid
sequenceDiagram
    actor K as Klienti
    actor S as Stafi
    participant W as React
    participant A as API
    participant D as PostgreSQL

    K->>S: tregon kodin QR
    S->>W: skanon me kamerë
    W->>A: POST /api/staff/cards/lookup
    A-->>W: Arta, 3 nga 9
    S->>W: Tacos pule, "Shto vulën"
    W->>A: POST /cards/{id}/stamps + requestId
    A->>D: SELECT klienti FOR UPDATE
    alt requestId është parë më parë
        A-->>W: e njëjta përgjigje, asnjë vulë e re
    else porosi e re
        A->>D: vula 4 dhe vizita, në një transaksion
        A-->>W: 4 nga 9, anulohet deri në 13:44
    end
    K->>A: karta rifreskohet çdo 4 sekonda
    A-->>K: 4 nga 9
```

### Modeli i të dhënave

```mermaid
erDiagram
    CUSTOMERS ||--o{ VISITS : ka
    PRODUCTS ||--o{ VISITS : "u porosit"
    STAFF ||--o{ VISITS : regjistroi
    REGISTERS |o--o{ VISITS : "te arka"
    REGISTERS |o--o{ SESSIONS : "hyrje nga"
    CUSTOMERS |o--o{ ACCESS_LOG : "u pa nga"

    CUSTOMERS {
        uuid id PK
        varchar name "bosh pas fshirjes"
        varchar email UK "bosh pas fshirjes"
        varchar card_code UK
        varchar qr_token UK
        smallint stamps "0 deri 9"
        timestamptz deletion_requested_at
        timestamptz erased_at
    }
    VISITS {
        uuid id PK
        uuid request_id UK
        varchar kind "STAMP, REWARD, PAID"
        smallint stamp_number
        timestamptz voided_at
    }
    SESSIONS {
        uuid id PK
        varchar kind "roli"
        varchar token_hash UK "SHA-256"
        timestamptz expires_at
    }
    STAFF {
        uuid id PK
        varchar name UK
        varchar pin_hash "BCrypt"
        timestamptz locked_until
    }
    REGISTERS {
        uuid id PK
        varchar name UK
        varchar pairing_code_hash
    }
    PRODUCTS {
        uuid id PK
        varchar name UK
        boolean active
    }
    ACCESS_LOG {
        uuid id PK
        varchar actor
        varchar action
    }
```

Rregullat e rëndësishme ruhen edhe në databazë: `CHECK (stamps BETWEEN 0 AND 9)`, dhe një llogari e fshirë refuzohet nëse mban ende emër ose email. Skema e plotë: [`V1__schema.sql`](backend/src/main/resources/db/migration/V1__schema.sql).

### Struktura e projektit

```text
FrenchTacos/
├── backend/                 Spring Boot API
│   ├── src/main/java/…/loyalty/
│   │   ├── customer/  staff/  owner/  visit/
│   │   ├── privacy/   session/  mail/
│   │   └── common/    config/
│   └── src/main/resources/db/migration/
├── frontend/                React SPA
│   ├── src/customer/  src/staff/  src/owner/
│   ├── src/i18n/            sq, en, it, es
│   └── e2e/                 testet Playwright
├── .github/workflows/ci.yml
├── deploy/                  instalimi pa Docker
└── docker-compose.yml
```

## Teknologjitë dhe arsyeja e secilës

Çdo varësi duhej ta meritonte vendin e saj.

| Teknologjia | Pse është këtu |
|---|---|
| **Spring Boot 4, Java 21** | Baza e API-së, me virtual threads për pritjet e SMTP-së dhe databazës |
| **PostgreSQL 18** | Bllokimi i rreshtit dhe kufizimet unike janë vetë garancia e vulave |
| **Flyway** | Skema versionohet bashkë me kodin; Hibernate vetëm e kontrollon |
| **Lombok** | Heq getter-at dhe builder-at nga entitetet. DTO-të janë `record` të Javës |
| **springdoc / OpenAPI** | Dokumentacioni del nga kodi, ndaj nuk vjetrohet |
| **Caffeine** | Kufizimi i provave në memorie, pa shtuar një server Redis |
| **React 19, TypeScript, Vite** | Tri ndërfaqe në një projekt; klienti nuk shkarkon kodin e stafit dhe të pronarit |
| **TanStack Query** | Karta rifreskohet vetë dhe gabimet trajtohen njësoj kudo |
| **qr-scanner, qrcode** | Leximi dhe vizatimi i kodit QR në vetë telefonin |
| **Testcontainers, Playwright** | Testet përdorin PostgreSQL dhe shfletues të vërtetë |

**Çfarë lamë jashtë me qëllim:** Redis, Kafka, mikrosherbimet, Redux, librari grafikësh dhe librari komponentësh. Asnjë prej tyre nuk zgjidh një problem që ky lokal e ka sot.

## Siguria

| Rreziku | Mbrojtja |
|---|---|
| Hamendja e kodit 6-shifror | 5 prova për kod, 10 minuta jetë, 5 kode në orë për email |
| Hamendja e PIN-it nga interneti | PIN-i provohet vetëm nga një telefon i lidhur me kod një-përdorimsh; 5 gabime e bllokojnë emrin 5 minuta |
| Vjedhja e sesionit nga databaza | Ruhet vetëm SHA-256 i tokenit |
| Vjedhja e sesionit me XSS | Cookie `HttpOnly`, `SameSite=Strict`, `Secure`, dhe Content Security Policy |
| CSRF | Token CSRF i detyrueshëm për çdo ndryshim |
| Zbulimi se kush ka kartë | Hyrja përgjigjet njësoj për çdo email |
| Kopjimi i kodit të shkurtër | QR-ja mban një token të rastësishëm 144-bitësh, jo kodin që shihet |
| Formula të fshehura në CSV | Qelizat që nisin me `=`, `+`, `-` ose `@` neutralizohen |

Çaktivizimi i një punonjësi ose një PIN i ri i mbyll menjëherë sesionet e tij.

## Privatësia si veçori

Klienti jep dy të dhëna dhe i kontrollon të dyja.

- **Pëlqimi është i ndarë.** Ofertat me email janë të paaktivizuara derisa klienti t'i zgjedhë.
- **Fshirja ka afat, jo premtim.** Karta mbyllet menjëherë. Nëse pronari nuk e përfundon kërkesën, sistemi e bën vetë para ditës së 30-të.
- **Raportet mbijetojnë, emrat jo.** Pas fshirjes, vizitat numërohen pa asnjë lidhje me personin.
- **24 muaj, pastaj zhduken.** Vizitat e vjetra dhe llogaritë joaktive pastrohen çdo natë në orën 03:00.
- **Edhe pronari lë gjurmë.** Hapja e një klienti, eksporti dhe fshirja shënohen në regjistrin e aksesit.
- **Eksporti respekton pëlqimin.** Emaili i plotë del në CSV vetëm për klientët që i duan ofertat.

> [!IMPORTANT]
> Njoftimi i privatësisë dhe kushtet në aplikacion janë drafte pune. Duhen kontrolluar nga një jurist para nisjes, dhe përkthimet nga folës amtarë.

## API

<img src="docs/images/swagger.png" alt="Swagger UI" />

Dokumentacioni i plotë është te [Swagger UI](http://localhost:8080/swagger-ui.html) dhe `/v3/api-docs` kur aplikacioni është i ndezur.

| Rruga | Roli | Për çfarë |
|---|---|---|
| `/api/auth/**` | publike | Regjistrimi dhe hyrja e klientit me kod |
| `/api/customer/**` | klienti | Karta, historiku, profili, eksporti, fshirja |
| `/api/register/**` | arka | Lidhja e telefonit, lista e stafit, PIN-i |
| `/api/staff/**` | stafi | Kërkimi i kartës, vulat, dhuratat, anulimi |
| `/api/owner/**` | pronari | Paneli, klientët, privatësia, cilësimet |

Gabimet ndjekin RFC 9457. Fusha `code` është e qëndrueshme, dhe frontend-i e përkthen në gjuhën e klientit:

```json
{ "status": 409, "title": "Conflict", "code": "REWARD_NOT_READY" }
```

## Zhvillimi lokal

Të duhen Java 21, Maven 3.9, Node 22.22 ose më i ri, dhe Docker.

```bash
# 1. Databaza dhe serveri i emailit
docker run -d --name ft-db -p 5432:5432 \
  -e POSTGRES_USER=frenchtacos -e POSTGRES_PASSWORD=vetem-lokale -e POSTGRES_DB=frenchtacos \
  postgres:18-alpine
docker run -d --name ft-mail -p 1025:1025 -p 8025:8025 axllent/mailpit

# 2. API-ja te http://localhost:8080
cd backend
DB_PASSWORD=vetem-lokale SECURE_COOKIES=false \
  OWNER_EMAIL=<emaili-yt> OWNER_PASSWORD=<të paktën 12 shenja> mvn spring-boot:run

# 3. Frontend-i te http://localhost:5173, në një terminal tjetër
cd frontend
npm ci
npm run dev
```

Vite i dërgon thirrjet `/api` te porti 8080. Emri, adresa, telefoni dhe emaili i lokalit ndryshohen në një vend: [`business.ts`](frontend/src/business.ts).

## Testet

```bash
cd backend  && mvn verify          # 33 teste integrimi, me PostgreSQL në Docker
cd frontend && npm test            # datat, numrat, përkthimet
cd frontend && npm run e2e         # kërkon aplikacionin e ndezur me Mailpit, OWNER_EMAIL dhe OWNER_PASSWORD
```

Testi kryesor Playwright e përshkon historinë e plotë: regjistrim, kod nga emaili i vërtetë, çiftim i arkës, **skanim i kodit QR përmes një kamere të simuluar**, nëntë vula, një anulim, porosia falas, dhe në fund fshirja e llogarisë.

Testet e backend-it kontrollojnë edhe rastet e vështira: 12 porosi paralele mbi një kartë, riprovimin me të njëjtin `requestId`, kufijtë e ditës në orën e Tiranës dhe afatet e fshirjes.

GitHub Actions i ekzekuton të gjitha në çdo push, bashkë me ndërtimin e plotë në Docker Compose.

## Vënia në punë

```bash
cp .env.example .env      # plotëso çdo vlerë
docker compose up --build -d
```

1. Vendos `SECURE_COOKIES=true` dhe `API_DOCS_ENABLED=false`.
2. Vendos `OWNER_EMAIL` dhe `OWNER_PASSWORD` (të paktën 12 shenja). Pronari krijohet në nisjen e parë; ndryshimet e mëvonshme te `.env` nuk e ndryshojnë.
3. Vendos një proxy me HTTPS përpara portit 3000. **Pa HTTPS, telefoni nuk e hap kamerën** dhe cookie-t e sigurta nuk punojnë.
4. Lidh një server SMTP të vërtetë me variablat `MAIL_*`.
5. Hyr te `/paneli`, shto produktet dhe stafin, pastaj një arkë, dhe shkruaj kodin e saj te `/stafi` në telefonin e lokalit.
6. Printo një kod QR që hap adresën tënde publike.
7. Bëj kopje rezervë të databazës rregullisht, p.sh. `pg_dump -U postgres frenchtacos > kopja.sql`, ose Backup në pgAdmin.

### Pa Docker, direkt në server

Për një server Linux me systemd që ka PostgreSQL, nginx dhe Java 21. Për ndërtimin duhen edhe Maven dhe Node 22.22 ose më i ri.

```bash
git clone https://github.com/seadmustafa/FrenchTacos.git
cd FrenchTacos
sudo ./deploy/install.sh https://karta.example.com <emaili-i-pronarit>
```

| Pjesa | Si instalohet |
|---|---|
| Databaza | Përdoruesi dhe databaza `frenchtacos` në PostgreSQL-in ekzistues |
| Backend-i | Shërbimi systemd `french-tacos`, në portën e parë të lirë nga 8081, vetëm te `127.0.0.1` |
| Frontend-i | Skedarë statikë te `/opt/french-tacos/web`, me nginx në portën e parë të lirë nga 3000 |
| Konfigurimi | `/etc/french-tacos.env`, me fjalëkalime të rastësishme që i lexon vetëm root |

Për përditësim, bëj `git pull` dhe ekzekutoje skriptin përsëri: portat dhe fjalëkalimet mbeten të njëjta. Për të ndryshuar një portë, ndrysho `PORT` ose `WEB_PORT` te konfigurimi dhe ekzekutoje sërish.

Me adresë `https://`, faqja dëgjon vetëm te `127.0.0.1`, ndaj proxy-ja TLS e serverit duhet të dërgojë te porta e saj. Shto variablat `MAIL_*` nga [`.env.example`](.env.example) te konfigurimi, sepse pa SMTP klientët nuk e marrin kodin.

Fjalëkalimin e emailit mund ta vendosësh me `sudo ./deploy/set-mail-password.sh`: nuk shfaqet gjatë shkrimit, provohet te serveri i emailit dhe ruhet vetëm nëse pranohet.

Log-et: `journalctl -u french-tacos -f`.

## Kufijtë e njohur dhe hapat e ardhshëm

- **Apple Wallet dhe Google Wallet.** Dizajni parashikon "Ruaje në Wallet". Të dyja kërkojnë llogari lëshuesi, dhe Apple edhe një certifikatë me pagesë. Deri atëherë, butoni "Ruaje në telefon" e shton kartën në ekranin kryesor ose e shkarkon kodin QR si foto.
- **Një instancë.** Kufizimi i provave mbahet në memorie. Me më shumë se një instancë, ai duhet të kalojë në databazë ose Redis.
- **Ofertat me email.** Pëlqimi ruhet dhe eksportohet, por dërgimi i fushatave nuk është ndërtuar.
- **Fjalëkalimi i pronarit.** Ende nuk ndryshohet nga paneli.

---

<div align="center">

**Rruga Mine Peza, Tiranë** 🌮 Porosia e dhjetë është nga ne.

</div>
