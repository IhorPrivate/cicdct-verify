# CI/CD/CT Pipeline: замітки лектора

Дисципліна «DevOps та основи Cloud-застосунків». Лекція з демо, 180 хвилин.
Демо є зразком для практичного проекту № 4 дисципліни «Адміністрування Unix-подібних операційних систем».

Ці замітки не для студентів і не для репозиторію: тут є повний код рішення.

## 1. Матеріали

| Що | Де | Для кого |
|---|---|---|
| Каркас застосунку (три сервіси) | `incident-triage/` | Студенти клонують його до заняття |
| Сторінка лекції | `lecturer/lecture.html` (працює без інтернету) | На проектор замість слайдів |
| Ці замітки | `lecturer/LECTURER_NOTES.md` | Лектор |
| Еталонне рішення | `lecturer/solution/` (розкладка як у репозиторії) | Лектор: репетиція і запасний варіант |
| Дані для сценаріїв | `lecturer/props/extra-train.csv` | Блок 6 |
| Перевірка без Jenkins | `lecturer/verify/verify.sh` | Репетиція; запасний варіант для блоку 5 |
| Збірка сторінки і заміток | `lecturer/build/build.py` | Якщо змінюєте рішення або тексти |

Сторінка лекції: ліворуч план із хронометражем і таймером, праворуч поточний блок. Стрілки ← і → перемикають блоки, `A−` і `A+` змінюють шрифт. Кожен лістинг має кнопку «Копіювати». Позначки «готово» біля кроків і стан таймера зберігаються в браузері.

Код на сторінці та в цих замітках не набрано вручну: `build.py` бере його з файлів у `lecturer/solution/`. Якщо ви зміните файл рішення, перезапустіть `python3 lecturer/build/build.py`, і сторінка та замітки оновляться.

### Хронометраж

| Від початку | Хв | Блок | Вид |
|---|---|---|---|
| 0:00 | 10 | 0. Мета і демо | теорія |
| 0:10 | 20 | 1. CI, CD і CT: словник і принципи | теорія |
| 0:30 | 25 | 2. Демо 1. Контейнеризація сервісів | демо |
| 0:55 | 25 | 3. Демо 2. CI у GitHub Actions | демо |
| 1:20 | 10 | Перерва | |
| 1:30 | 25 | 4. Демо 3. Gitea і Jenkins у контейнерах | демо |
| 1:55 | 40 | 5. Демо 4. Jenkinsfile: CI → CT → поріг → CD | демо |
| 2:35 | 15 | 6. Замкнений цикл: два pull request'и | демо |
| 2:50 | 10 | 7. Підсумок і практичний проект № 4 | теорія |

Якщо відстаєте, скорочуйте в такому порядку: словник у блоці 1; ручний набір файлів (вставляйте кнопкою); крок 3.3 (правило гілки показати без злиття); об'єднати кроки 5.2 і 5.3; у блоці 6 лишити тільки другий сценарій. Блоки 5 і 6 не скорочуйте за рахунок суті: це мета заняття.

## 2. Підготовка

### Що має бути на машині лектора

- Docker Engine з плагінами compose і buildx; користувач у групі `docker`.
- `git`, `curl`, `jq`, `openssl`.
- JDK 25 і Node.js 22. Потрібні лише для кроку 0.1 (запуск каркаса без контейнерів).
- Вільні порти: 3000 (Gitea), 8080 (Jenkins), 8081, 8082, 8090 (застосунок), 5173 (Vite у кроці 0.1).
- Від 8 ГБ оперативної пам'яті та близько 10 ГБ вільного диска.
- Обліковий запис GitHub.
- У файлі `/etc/hosts` рядок `127.0.0.1 jenkins gitea`. Jenkins і Gitea посилаються одне на одного за іменами контейнерів (`http://jenkins:8080`, `http://gitea:3000`); без цього рядка посилання «Details» біля статусу збірки в pull request не відкриються в браузері хоста. Для браузера `gitea:3000` і `localhost:3000` це різні сайти, тому після переходу з Jenkins Gitea попросить увійти ще раз.
- Каталог `/opt/mlops/models`. У Linux його створить Docker (власник root). У Docker Desktop на macOS шлях `/opt` спершу треба додати в Settings → Resources → File sharing.
- Демо перевірено лише на Linux (runner'и GitHub, amd64). На macOS і у Windows/WSL воно не запускалося; студентам із Windows радьте клонувати репозиторій усередині WSL.

### Два репозиторії, а не один

Каркас, який клонують студенти, має лишатися чистим: у ньому не повинно з'явитися рішення ні в `main`, ні в інших гілках. Тому на занятті працюйте в окремому «живому» репозиторії.

```bash
# один раз: опублікувати каркас для студентів
cd incident-triage && git init -b main && git add . && git commit -m "Incident Triage skeleton"
git remote add skeleton git@github.com:<ви>/incident-triage.git && git push -u skeleton main

# перед кожним заняттям: створіть на GitHub порожній репозиторій incident-triage-live, він стає origin
git remote remove origin 2>/dev/null
git remote add origin git@github.com:<ви>/incident-triage-live.git && git push -u origin main
```

Після заняття «живий» репозиторій можна показати студентам як результат або видалити. Каркас залишається незмінним.

### За день до заняття

1. Пройдіть усе демо повністю за розділом 3. Це обов'язково: воно прогріває кеші й показує, що працює саме на вашій машині та у вашій мережі.
2. Запустіть `lecturer/verify/verify.sh incident-triage-робоча-копія` на копії з накладеним рішенням: скрипт виконує ті самі етапи, що Jenkinsfile, і друкує `RESULT: PASS`.
3. Не видаляйте том `triage-cache` після репетиції: у ньому лежать модель ембеддингів і бібліотеки (сотні мегабайтів), які інакше завантажуватимуться на парі.
4. Скиньте стан (нижче) і переконайтеся, що образи `eclipse-temurin`, `node`, `nginx`, `gitea`, `jenkins` лишилися в локальному Docker.
5. Зробіть знімки екрана: зелений pull request на GitHub, збірка в Jenkins, історія webhook у Gitea, застосунок із версією моделі. Це страховка на випадок проблем із мережею.

### Скидання стану між прогонами

```bash
cd incident-triage                     # робоча копія з рішенням
TAG=x MODEL_DIR=/tmp docker compose down   # застосунок; compose вимагає обидві змінні навіть для down
(cd platform && docker compose down -v && rm -f .env)   # Gitea і Jenkins разом із томами
docker image ls --format '{{.Repository}}:{{.Tag}}' 'incident-triage/*' | xargs -r docker image rm
docker run --rm -v /opt/mlops/models:/m alpine sh -c 'rm -rf /m/*'   # каталоги моделей належать root
git checkout main && git reset --hard skeleton/main && git clean -fdx -e node_modules
git branch | grep -v main | xargs -r git branch -D
# том triage-cache НЕ видаляємо
```

Обидва стеки мають `restart: unless-stopped`: після перезавантаження машини вони піднімуться самі й займуть порти. Каталог моделі тієї версії, яка зараз розгорнута, не видаляйте окремо від застосунку: сервіс помітить це лише після перезапуску і почне відповідати 503.

### За годину до заняття

- Відкрийте в браузері: сторінку лекції, «живий» репозиторій на GitHub, порожні вкладки для `localhost:3000`, `localhost:8080`, `localhost:8090`.
- Перевірте мережу аудиторії: `docker pull hello-world`, `curl -I https://repo.maven.apache.org`, `curl -I https://github.com`.
- Термінал із великим шрифтом у корені робочої копії; другий термінал для команд на хості (`ls /opt/mlops/models`).
- Виконайте крок 0.1 і залиште каркас запущеним до початку.

## 3. Сценарій заняття блок за блоком


### Блок 0. Мета і демо (10 хв)


**Мета.** До кінця заняття зміна в pull request сама проходить шлях до працюючого застосунку з новою моделлю.


**Що сказати.**

- Почніть із кінцевого результату: на схемі pipeline запустіть сценарій «Добрий PR» і скажіть, що наприкінці заняття це відбуватиметься насправді.
- Покажіть застосунок: введіть інцидент, покажіть категорію і позначку моделі. Поясніть, що модель це файл індексу з прикладів, а не нейромережа, яку ми навчаємо годинами: навчання триває секунди, тому його зручно показувати в pipeline.
- Наголосіть на правилі заняття: у репозиторії немає жодного файла автоматизації. Студенти мають бачити, що кожен рядок pipeline з'явився на їхніх очах.
- Запитання про ручні кроки краще поставити до того, як показувати відповідь: перелік, який назвуть студенти, запишіть на дошці й повертайтеся до нього в кінці.


#### Крок 0.1. Запустити каркас без контейнерів

Показуємо відправну точку: застосунок працює, але кожна дія ручна. Щоб не чекати завантажень на парі, зберіть і навчіть заздалегідь, а на занятті лише запустіть.

Команди:

```bash
cd ai-service && ./mvnw -q package -DskipTests
java -jar target/ai-service.jar train        # model/vector-store.json, model/metrics.json
java -jar target/ai-service.jar &            # http://localhost:8082
cd ../backend && ./mvnw -q spring-boot:run &   # http://localhost:8081
cd ../frontend && npm install && npm run dev  # http://localhost:5173
```

**Що має вийти.** На http://localhost:5173 створюємо інцидент «Replication lag on the orders database keeps growing» і бачимо категорію `DATABASE`. Позначка моделі в заголовку показує версію `local`.

**Типова помилка.** Після показу зупиніть усі три процеси: порти 8081 і 8082 далі потрібні контейнерам.


**Час.** Каркас запустіть до початку заняття. На парі досить 2–3 хвилин на показ інтерфейсу.


**Якщо щось пішло не так.**

- Якщо локальний запуск не вдався, не витрачайте час: покажіть застосунок із контейнерів, зібраних напередодні (`TAG=dev docker compose up -d --wait`), і рухайтеся далі.


**Запитання до аудиторії.** Що зараз треба зробити руками, щоб зміна в `train.csv` дійшла до користувача?

*Очікувана відповідь.* Зібрати ai-service, запустити тести, запустити `train`, перевірити точність, перенести модель, перезапустити сервіс, переконатися, що все працює. Сім ручних кроків, кожен можна забути. Саме їх ми сьогодні автоматизуємо.


### Блок 1. CI, CD і CT: словник і принципи (20 хв)


**Мета.** Спільна мова на решту заняття: що означає кожна з трьох літер і за якими принципами будують pipeline.


**Що сказати.**

- CI: підкресліть, що це практика команди, а не інструмент. Jenkins без частих злиттів не дає CI.
- CD: розведіть Delivery і Deployment через запитання «хто натискає кнопку?». Скажіть, що сьогоднішнє демо це Deployment, і що в більшості компаній для production лишають кнопку.
- CT: головна думка блоку. Модель псується без змін у коді, тому в ML-системі є третій контур автоматизації. Перелічіть тригери: зміна коду, нові дані, розклад, сигнал моніторингу. У демо тригер один, pull request.
- DORA: не зачитуйте таблицю. Запитайте, яким був би change lead time для зміни в `train.csv` за ручного процесу, і запишіть відповідь: порівняєте в блоці 6.
- Принципи: пройдіть список швидко й скажіть, що кожен із них студенти побачать у коді. У відповідних місцях демо називайте принцип уголос.
- Словник на сторінці розгортається клацанням. Оберіть два-три приклади з практики (Knight Capital, CrowdStrike, tj-actions), решту лишіть студентам на самостійний перегляд. Докладні версії всіх прикладів є в розділі 4 цих заміток.
- Вправу «CI, CT чи CD?» робіть з аудиторією вголос: зачитуйте дію, чекайте відповідей, натискайте кнопку.


**Час.** Найлегше перевитратити час саме тут. Якщо на 30-й хвилині ви ще в теорії, пропустіть словник: приклади можна розповісти під час очікування збірок у блоках 3 і 5.


### Блок 2. Демо 1. Контейнеризація сервісів (25 хв)


**Мета.** Кожен сервіс стає образом, який однаково збирається на ноутбуці, у GitHub Actions і в Jenkins.


**Що сказати.**

- Перед першим Dockerfile назвіть мету: CI-серверу потрібен лише Docker. Усе інше (JDK, Maven, Node) приїжджає в образах.
- На `backend/Dockerfile` поясніть три етапи й рядок `--mount=type=cache`: сховище Maven живе в кеші BuildKit, тому залежності завантажуються один раз на машину. Запустіть збірку двічі, щоб студенти побачили кеш. Класичний порядок шарів («залежності раніше за код») покажіть на `frontend/Dockerfile`.
- Ціль `test`: тут з'являється перший поріг якості заняття. У `pom.xml` стоїть вимога 90 % покриття рядків; `verify` падає, якщо покриття нижче. Це той самий принцип, що й поріг accuracy далі.
- ai-service: поясніть, чому дані лежать в образі, а модель ні. Дані це вхід навчання, вони версіонуються разом із кодом. Модель це результат, у неї власний життєвий цикл.
- Дві команди `docker run` перед навчанням: перша від root лише передає каталог користувачу `app`, друга навчає без привілеїв. Це найменші привілеї на практиці.
- `compose.yaml`: зверніть увагу, що в ньому немає `build:`. Compose тут інструмент розгортання, а не збірки.


#### Крок 2.1. backend: Dockerfile з етапами `build`, `test`, `runtime`

Один файл дає і перевірку, і артефакт. Ціль `test` стане етапом тестів у Jenkins, де немає ні JDK, ні Maven.

Файл `backend/Dockerfile`:

```dockerfile
# syntax=docker/dockerfile:1
# One Dockerfile, three targets: build -> test (the CI gate) -> runtime (what we ship).

# Base image tags float; production pins a digest (image@sha256:...)
FROM eclipse-temurin:25-jdk AS build
WORKDIR /src
COPY mvnw pom.xml ./
COPY .mvn .mvn
COPY src src
# ~/.m2 is a BuildKit cache on the build host: dependencies download once, not on every build
RUN --mount=type=cache,target=/root/.m2 ./mvnw -B -ntp package -DskipTests

# `docker build --target test .` runs the tests and the coverage check on the same sources
FROM build AS test
RUN --mount=type=cache,target=/root/.m2 ./mvnw -B -ntp verify

# Runtime: JRE only, no sources, no Maven, not root
FROM eclipse-temurin:25-jre AS runtime
# curl is only for HEALTHCHECK: the Temurin image ships neither curl nor wget
RUN apt-get update && apt-get install -y --no-install-recommends curl \
    && rm -rf /var/lib/apt/lists/* \
    && useradd --system --user-group --uid 10001 app
WORKDIR /app
COPY --from=build /src/target/backend.jar app.jar
USER app
EXPOSE 8081
HEALTHCHECK --interval=10s --start-period=60s CMD curl -fsS http://localhost:8081/actuator/health || exit 1
ENTRYPOINT ["java", "-jar", "app.jar"]
```

Файл `backend/.dockerignore` (щоб у контекст збірки не потрапляло зайве):

```text
# Keep the build context small and reproducible: sources come in, local build output does not
target/
.idea/
*.iml
```

Команди:

```bash
export TAG=dev
docker build --target test backend              # збірка і тести
docker build -t incident-triage/backend:$TAG backend   # фінальний образ, шари з кешу
docker image ls incident-triage/backend
```

**Що має вийти.** Перша команда показує `Tests run: ..., Failures: 0` і `BUILD SUCCESS`. Друга завершується за секунди, бо етап `build` уже в кеші.

**Типова помилка.** Якщо кожна збірка заново завантажує залежності Maven, не працює кеш BuildKit: перевірте `docker buildx version` і рядок `--mount=type=cache` у Dockerfile.

#### Крок 2.2. ai-service: той самий образ і служить, і навчає

Образ містить дані та режим `train`. Модель пишемо у каталог на хості, кеш завантажень тримаємо в томі `triage-cache`.

Файл `ai-service/Dockerfile`:

```dockerfile
# syntax=docker/dockerfile:1
# One Dockerfile, three targets: build -> test (the CI gate) -> runtime (serves or trains).

FROM eclipse-temurin:25-jdk AS build
WORKDIR /src
COPY mvnw pom.xml ./
COPY .mvn .mvn
COPY src src
# ~/.m2 is a BuildKit cache on the build host: dependencies download once, not on every build
RUN --mount=type=cache,target=/root/.m2 ./mvnw -B -ntp package -DskipTests

# `docker build --target test .` runs the tests and the coverage check on the same sources
FROM build AS test
RUN --mount=type=cache,target=/root/.m2 ./mvnw -B -ntp verify

# Runtime: JRE only, not root. `docker run IMAGE` serves, `docker run IMAGE train` trains.
FROM eclipse-temurin:25-jre AS runtime
# curl is only for HEALTHCHECK: the Temurin image ships neither curl nor wget.
# /model and /cache belong to the app user, so a fresh named volume inherits that owner.
RUN apt-get update && apt-get install -y --no-install-recommends curl \
    && rm -rf /var/lib/apt/lists/* \
    && useradd --system --user-group --uid 10001 app \
    && mkdir /model /cache && chown app:app /model /cache
WORKDIR /app
COPY --from=build /src/target/ai-service.jar app.jar
# The dataset ships with the image: CT needs the image plus the embedding model download
COPY data data
# Runtime downloads (ONNX model, DJL native libraries) go to one cache volume, not to HOME
ENV TRIAGE_MODEL_DIR=/model \
    SPRING_AI_EMBEDDING_TRANSFORMER_CACHE_DIRECTORY=/cache/onnx \
    DJL_CACHE_DIR=/cache/djl
USER app
EXPOSE 8082
# Long start period: a cold cache means downloading the embedding model and native libraries
HEALTHCHECK --interval=10s --start-period=300s CMD curl -fsS http://localhost:8082/actuator/health || exit 1
ENTRYPOINT ["java", "-jar", "app.jar"]
```

Файл `ai-service/.dockerignore`:

```text
# Keep the build context small and reproducible. data/ is NOT ignored: the image needs it.
target/
model/
.idea/
*.iml
```

Команди:

```bash
docker build --target test ai-service
docker build -t incident-triage/ai-service:$TAG ai-service
export MODEL_DIR=/opt/mlops/models/$TAG
# каталог створює демон Docker від root, передаємо його користувачу app
docker run --rm --user 0 --entrypoint install -v "$MODEL_DIR:/model" \
    incident-triage/ai-service:$TAG -d -o app -g app /model
docker run --rm -v "$MODEL_DIR:/model" -v triage-cache:/cache \
    -e TRIAGE_MODEL_VERSION=$TAG incident-triage/ai-service:$TAG train
cat $MODEL_DIR/metrics.json
```

**Що має вийти.** У `/opt/mlops/models/dev` на хості з'явилися `vector-store.json` і `metrics.json` з `"accuracy" : 1.0`, `trainSize` 150, `testSize` 50.

**Типова помилка.** Перший запуск завантажує модель ембеддингів і бібліотеки (сотні мегабайтів). Зробіть його до заняття: том `triage-cache` збереже завантажене.

#### Крок 2.3. frontend: збірка на Node, роздача через nginx

У фінальному образі немає Node і вихідного коду, лише статичні файли. Тут видно класичний порядок шарів: спершу залежності, потім код. nginx також проксує `/api` на backend, тому браузеру потрібна одна адреса.

Файл `frontend/Dockerfile`:

```dockerfile
# syntax=docker/dockerfile:1
# Build the SPA with Node, serve the static files with an unprivileged nginx.

# Debian-based Node image
FROM node:22-slim AS build
WORKDIR /app
# Dependencies before sources: this npm ci layer is reused until package*.json changes
COPY package.json package-lock.json ./
RUN --mount=type=cache,target=/root/.npm npm ci
COPY . .
# The build script type-checks first (tsc -b && vite build)
RUN npm run build

# nginx as a non-root user, listening on 8080
FROM nginx/nginx-unprivileged:1.30-alpine AS runtime
COPY nginx.conf /etc/nginx/conf.d/default.conf
COPY --from=build /app/dist /usr/share/nginx/html
EXPOSE 8080
HEALTHCHECK --interval=10s CMD curl -fsS -o /dev/null http://127.0.0.1:8080/ || exit 1
```

Файл `frontend/nginx.conf`:

```nginx
# Static SPA plus /api proxied to the backend: one origin for the browser, so no CORS.
server {
    listen 8080;
    root /usr/share/nginx/html;

    location /api/ {
        proxy_pass http://backend:8081;
        proxy_set_header Host $http_host;
    }
}
```

Файл `frontend/.dockerignore`:

```text
# Dependencies are installed inside the image (npm ci), never copied from the host
node_modules/
dist/
```

Команди:

```bash
docker build -t incident-triage/frontend:$TAG frontend
```

**Що має вийти.** Збірка проходить `npm ci`, перевірку типів і `vite build`; образ займає десятки мегабайтів.

#### Крок 2.4. compose.yaml: три образи як один застосунок

Файл лише посилається на готові образи за тегом: розгортаємо рівно те, що зібрали й перевірили. Той самий файл потім виконає Jenkins.

Файл `compose.yaml`:

```yaml
# Application stack. Images are built once by the pipeline and only referenced here (no build:),
# so the deployment runs the tested images and the gated model. The embedding model is in neither:
# it is downloaded on first use into the triage-cache volume shared with training.
# Healthchecks come from each image's HEALTHCHECK. Ports are published on localhost only.
# Usage: TAG=... MODEL_DIR=/abs/path docker compose up -d --wait
name: incident-triage

services:
  ai-service:
    image: incident-triage/ai-service:${TAG:?set TAG to the image tag to deploy}
    volumes:
      - ${MODEL_DIR:?set MODEL_DIR to the trained model directory}:/model:ro  # the model that passed the gate
      - cache:/cache         # warm downloads from the CT stage
    ports:
      - "127.0.0.1:8082:8082"
    restart: unless-stopped

  backend:
    image: incident-triage/backend:${TAG}
    environment:
      TRIAGE_AI_BASE_URL: http://ai-service:8082
    ports:
      - "127.0.0.1:8081:8081"
    depends_on:
      ai-service:
        condition: service_healthy
    restart: unless-stopped

  frontend:
    image: incident-triage/frontend:${TAG}
    ports:
      - "127.0.0.1:8090:8080"
    depends_on:
      backend:
        condition: service_healthy
    restart: unless-stopped

volumes:
  # Created by the CT stage (docker run -v triage-cache:/cache) and shared with it
  cache:
    name: triage-cache
    external: true
```

Команди:

```bash
docker compose up -d --wait        # TAG і MODEL_DIR беруться з оточення
docker compose ps
curl -s localhost:8081/api/model
```

**Що має вийти.** Усі три контейнери `healthy`. На http://localhost:8090 працює застосунок, позначка моделі показує `dev`.

**Типова помилка.** `MODEL_DIR` має бути абсолютним шляхом. Якщо ai-service не стає healthy, дивіться `docker compose logs ai-service`: найчастіше каталог моделі порожній.


**Час.** Файли вставляйте кнопкою «Копіювати» і читайте вголос із коментарями. Набирати вручну варто лише перший Dockerfile, і то якщо є запас часу.


**Якщо щось пішло не так.**

- Збірка Maven у контейнері триває довго: говоріть про шари й кеш, поки вона йде. Якщо мережа аудиторії не дозволяє завантажити залежності, покажіть збірку з кешу, прогрітого вдома.
- Порт зайнятий (8081, 8082, 8090): `docker compose down` попереднього запуску або зупиніть процеси з блоку 0.


**Запитання до аудиторії.** Чому у `frontend/Dockerfile` спершу копіюємо `package.json` і виконуємо `npm ci`, а вже потім копіюємо решту коду?

*Очікувана відповідь.* Шари кешуються по порядку. Залежності змінюються рідко, код часто. Поки `package.json` і `package-lock.json` ті самі, шар із `npm ci` береться з кешу. У Java-сервісах тієї самої мети досягнуто інакше: сховище Maven лежить у кеші BuildKit.


### Блок 3. Демо 2. CI у GitHub Actions (25 хв)


**Мета.** Кожен pull request на GitHub автоматично проходить збірку, тести і збірку образів.


**Що сказати.**

- Покажіть відповідність: подія → workflow → job → step. Попросіть студентів знайти в файлі, де вказано подію і де обмежено права.
- Матриця: дві Java-служби перевіряються одним описом. Запитайте, що доведеться змінити, якщо з'явиться третій сервіс.
- Поки workflow працює, розкажіть приклад tj-actions (розділ 4.25) і поясніть, чому в production дії фіксують за хешем коміту. У нашому файлі для читабельності стоять версії.
- Червона перевірка обов'язкова: без неї студенти не побачать, заради чого все це. Після `revert` дайте перевіркам позеленіти.
- Правило гілки показуйте в інтерфейсі GitHub. Скажіть, що це частина pipeline, хоч вона й не у файлі: саме правило перетворює перевірку з поради на вимогу.
- Перехід до наступного блоку через запитання зі сторінки: чому ми не зупиняємося на GitHub Actions.


#### Крок 3.1. Workflow: CI на кожен pull request

Три job'и перевіряють сервіси паралельно, четверта збирає образи. Токен має лише право читання.

Файл `.github/workflows/ci.yaml`:

```yaml
# CI: fast feedback on pull requests, and main is tested again after a merge (its caches then
# warm new pull requests). Builds images but pushes nothing.
name: CI

on:
  push:
    branches: [main]
  pull_request:
    branches: [main]

# Least privilege: the token can only read the repository
permissions:
  contents: read

# A newer run for the same PR or branch cancels the one it supersedes
concurrency:
  group: ${{ github.workflow }}-${{ github.ref }}
  cancel-in-progress: true

# Action tags such as @v7 float; production pins each action to a commit SHA
jobs:
  java:
    name: test (${{ matrix.service }})
    runs-on: ubuntu-latest
    strategy:
      fail-fast: false
      matrix:
        service: [backend, ai-service]
    defaults:
      run:
        working-directory: ${{ matrix.service }}
    steps:
      - uses: actions/checkout@v7
      - uses: actions/setup-java@v6
        with:
          distribution: temurin
          java-version: '25'
          cache: maven
          cache-dependency-path: ${{ matrix.service }}/pom.xml
      - run: ./mvnw -B -ntp verify
      # Reports are most useful when the build failed
      - uses: actions/upload-artifact@v7
        if: always()
        with:
          name: reports-${{ matrix.service }}
          path: |
            ${{ matrix.service }}/target/surefire-reports/
            ${{ matrix.service }}/target/site/jacoco/
          if-no-files-found: ignore

  frontend:
    runs-on: ubuntu-latest
    defaults:
      run:
        working-directory: frontend
    steps:
      - uses: actions/checkout@v7
      - uses: actions/setup-node@v7
        with:
          node-version: '22'
          cache: npm
          cache-dependency-path: frontend/package-lock.json
      - run: npm ci
      - run: npm run build   # tsc -b && vite build: type check included

  docker:
    name: image (${{ matrix.service }})
    needs: [java, frontend]
    runs-on: ubuntu-latest
    strategy:
      matrix:
        service: [backend, ai-service, frontend]
    steps:
      - uses: actions/checkout@v7
      - uses: docker/setup-buildx-action@v4
      - uses: docker/build-push-action@v7
        with:
          context: ${{ matrix.service }}
          push: false
          cache-from: type=gha,scope=${{ matrix.service }}
          cache-to: type=gha,mode=max,scope=${{ matrix.service }}
```

Команди:

```bash
git checkout -b ci
git add . && git commit -m "Containerize services and add CI workflow"
git push -u origin ci
# на GitHub: Compare & pull request
```

**Що має вийти.** У pull request з'являються перевірки workflow `CI`; за кілька хвилин усі зелені. У вкладці Actions видно паралельні job'и та артефакти зі звітами тестів.

#### Крок 3.2. Червона перевірка: зламати тест навмисно

Pipeline, який ніколи не падав, нічого не довів. Показуємо, що помилка зупиняє злиття.

Команди:

```bash
sed -i 's/UNCLASSIFIED/UNKNOWN/' backend/src/main/java/com/example/triage/backend/model/Classification.java
git commit -am "Break a test on purpose" && git push
# дочекатися червоної перевірки, відкрити лог job'и test (backend)
git revert --no-edit HEAD && git push
```

**Що має вийти.** Job `test (backend)` червона, у лозі видно назву тесту, що впав. Після `revert` перевірки знову зелені.

#### Крок 3.3. Зробити перевірки обов'язковими і злити

Без правила гілки зелена галочка лише порада. З правилом кнопка Merge недоступна, доки CI не пройде.

Команди:

```bash
# GitHub: Settings → Rules → Rulesets → New branch ruleset для main
#   Require a pull request before merging
#   Require status checks to pass: вибрати job'и workflow CI
# потім Merge pull request
git checkout main && git pull
```

**Що має вийти.** `main` містить Dockerfile, compose.yaml і workflow. Прямий `git push origin main` тепер відхиляється.


**Час.** Під час перевірки на GitHub перший запуск workflow зайняв близько 3,5 хвилини (тести backend і ai-service по хвилині, образи до двох хвилин), наступні близько хвилини завдяки кешу. Не чекайте мовчки: це час для прикладів із практики.


**Якщо щось пішло не так.**

- GitHub недоступний або Actions у черзі: покажіть знімки екрана з репетиції та переходьте до блоку 4. Локальна частина від GitHub не залежить.
- Якщо репозиторій на GitHub приватний на безплатному тарифі, правила гілок можуть бути недоступні: покажіть налаштування на публічному репозиторії.


**Запитання до аудиторії.** Чому на цьому можна було б зупинитися і чому ми йдемо далі?

*Очікувана відповідь.* Для CI хмарного runner досить. Але навчання потребує даних і місця на нашій машині, розгортання потребує доступу до нашого сервера, а хвилини runner'ів коштують грошей. Тому CT і CD робимо на власній платформі.


### Блок ☕. Перерва (10 хв)


**Мета.** Перед перервою запустіть завантаження образів для наступного блоку, щоб не чекати потім.


**Що сказати.**

- Перед перервою запустіть завантаження образів. Після перерви перевірте, що всі три контейнери застосунку з блоку 2 ще працюють.


#### Крок ☕. Завантажити образи платформи заздалегідь

Щоб наступний блок почався з роботи, а не з очікування.

Команди:

```bash
docker pull gitea/gitea:1.26
docker pull jenkins/jenkins:lts-jdk21
docker pull docker:cli
```


### Блок 4. Демо 3. Gitea і Jenkins у контейнерах (25 хв)


**Мета.** Власна платформа: Git-сервер і CI-сервер підняті однією командою, pull request у Gitea запускає Jenkins через webhook.


**Що сказати.**

- Мотивація: дані, доступ до сервера розгортання, вартість. Скажіть, що гібридна схема (хмарний CI для коду, власна платформа для навчання і розгортання) типова для ML-команд.
- `platform/compose.yaml`: три рядки, на яких варто зупинитися. Сокет Docker: Jenkins керує Docker хоста, і це права root (розділ 4.16). Каталог `/opt/mlops/models` підключено за тим самим шляхом, що й на хості: поясніть чому, це знадобиться в блоці 5. `ALLOWED_HOST_LIST`: Gitea за замовчуванням не надсилає webhook на внутрішні адреси. Ще один рядок вартий згадки: `GITEA__actions__ENABLED: "false"`. Gitea має власний аналог GitHub Actions; тут його вимкнено, інакше наш `ci.yaml` створював би в кожному pull request перевірку, яка вічно чекає на runner. Порти опубліковано лише на `127.0.0.1`, щоб Jenkins із сокетом Docker не було видно з мережі аудиторії.
- `bootstrap.sh`: не читайте його повністю. Назвіть чотири дії (користувач, токен, репозиторій, push) і покажіть, що токен потрапляє у файл `.env`, а не в git.
- Jenkins як код: відкрийте вебінтерфейс лише після запуску й покажіть, що завдання вже є, хоча ніхто нічого не клацав. Потім покажіть webhook у Gitea: його створив Jenkins.
- Поки збирається образ Jenkins (кілька хвилин), розкажіть приклад GitLab 2017 (розділ 4.15) про відновлення, яке ніколи не перевіряли.


#### Крок 4.1. platform/compose.yaml: Gitea і Jenkins

Уся платформа описана одним файлом. Зверніть увагу на три рядки Jenkins: сокет Docker, каталог моделей за тим самим шляхом і дозвіл Gitea надсилати webhook на `jenkins`.

Файл `platform/compose.yaml`:

```yaml
# Lecture platform: Gitea (Git server) and Jenkins (CI server) as containers on one Docker host.
# Order: docker compose up -d gitea -> ./bootstrap.sh -> docker compose up -d --build jenkins
# Values like GITEA_TOKEN come from .env, which bootstrap.sh writes. Lecture stand only: the token
# (all scopes) and the one password for Gitea and Jenkins are environment variables of the Jenkins
# controller, so every `sh` step of every build can read them.
# Ports listen on localhost only: a Jenkins holding the Docker socket must not face the classroom LAN.
name: platform

services:
  gitea:
    image: gitea/gitea:1.26
    container_name: gitea
    environment:
      GITEA__security__INSTALL_LOCK: "true"           # no web installer: configured by env
      GITEA__database__DB_TYPE: sqlite3
      GITEA__server__ROOT_URL: http://localhost:3000/ # the URL students open in the browser
      GITEA__server__DISABLE_SSH: "true"
      GITEA__service__DISABLE_REGISTRATION: "true"
      GITEA__webhook__ALLOWED_HOST_LIST: jenkins      # webhooks may call the Jenkins container only
      GITEA__actions__ENABLED: "false"                # Jenkins is the CI here: no runner, no pending checks
    volumes:
      - gitea-data:/data
    ports:
      - "127.0.0.1:3000:3000"
    restart: unless-stopped

  jenkins:
    build: ./jenkins
    image: platform/jenkins:local
    container_name: jenkins
    environment:
      JENKINS_ADMIN_ID: ${GITEA_ADMIN_USER:-}
      JENKINS_ADMIN_PASSWORD: ${GITEA_ADMIN_PASSWORD:-}
      GITEA_ADMIN_USER: ${GITEA_ADMIN_USER:-}
      GITEA_TOKEN: ${GITEA_TOKEN:-}
    # The host's docker group opens the socket: root-equivalent on the host, a lab-only shortcut
    group_add:
      - "${DOCKER_GID:-0}"
    volumes:
      - jenkins-home:/var/jenkins_home
      - /var/run/docker.sock:/var/run/docker.sock      # Docker-outside-of-Docker
      - /opt/mlops/models:/opt/mlops/models            # SAME path: the host daemon mounts it into builds
    ports:
      - "127.0.0.1:8080:8080"
    depends_on:
      - gitea
    restart: unless-stopped

volumes:
  gitea-data:
  jenkins-home:
```

Файл `platform/.gitignore` (файл .env із токеном не має потрапити в git):

```text
# Written by bootstrap.sh: holds the Gitea token and admin password
.env
```

Команди:

```bash
cd platform
docker compose up -d gitea
```

**Що має вийти.** http://localhost:3000 відкриває Gitea без майстра встановлення.

#### Крок 4.2. bootstrap.sh: користувач, токен, репозиторій

Те, що зазвичай клацають у вебінтерфейсі, записано скриптом: його можна повторити й перевірити. Скрипт безпечно запускати вдруге.

Файл `platform/bootstrap.sh`:

```bash
#!/usr/bin/env bash
# Prepares Gitea for Jenkins: admin user, API token, repository, first push, platform/.env.
# Safe to re-run: the password in .env always works, an existing repository is never overwritten.
# Order: docker compose up -d gitea -> ./bootstrap.sh -> docker compose up -d --build jenkins
set -euo pipefail
cd "$(dirname "$0")"

GITEA_URL=http://localhost:3000
REPO=incident-triage
# Re-runs keep the user, password and token from the previous run
# shellcheck source=/dev/null
if [ -f .env ]; then set -a; . ./.env; set +a; fi
ADMIN_USER=${GITEA_ADMIN_USER:-ci-admin}
ADMIN_PASSWORD=${GITEA_ADMIN_PASSWORD:-$(openssl rand -hex 12)}
TOKEN=${GITEA_TOKEN:-}

gitea() { docker exec -u git gitea gitea "$@"; }
api() { curl -fsS -H "Authorization: token $TOKEN" -H 'Content-Type: application/json' "$@"; }

echo "Waiting for Gitea at $GITEA_URL ..."
for _ in $(seq 60); do curl -fs "$GITEA_URL/api/healthz" > /dev/null && break; sleep 2; done
curl -fsS "$GITEA_URL/api/healthz" > /dev/null

if gitea admin user list | awk 'NR > 1 { print $2 }' | grep -qx "$ADMIN_USER"; then
    echo "User $ADMIN_USER exists, setting the password from .env (or a new one)"
    gitea admin user change-password --username "$ADMIN_USER" --password "$ADMIN_PASSWORD" \
        --must-change-password=false
else
    gitea admin user create --admin --username "$ADMIN_USER" --password "$ADMIN_PASSWORD" \
        --email "$ADMIN_USER@example.com" --must-change-password=false
fi

# A token for machines (Jenkins, this script). It has ALL scopes: acceptable on a lecture stand only
if [ -z "$TOKEN" ] || ! api "$GITEA_URL/api/v1/user" > /dev/null 2>&1; then
    TOKEN=$(gitea admin user generate-access-token --username "$ADMIN_USER" \
        --token-name "jenkins-$(date +%s)" --scopes all --raw)
fi

status=$(curl -s -o /dev/null -w '%{http_code}' -X POST -H "Authorization: token $TOKEN" \
    -H 'Content-Type: application/json' -d "{\"name\":\"$REPO\",\"default_branch\":\"main\"}" \
    "$GITEA_URL/api/v1/user/repos")
case $status in
    201) echo "Repository $ADMIN_USER/$REPO created" ;;
    409) echo "Repository $ADMIN_USER/$REPO exists" ;;
    *) echo "Creating the repository failed: HTTP $status" >&2; exit 1 ;;
esac

# The remote URL carries no secret; the token travels in a header for the first push only.
# Push only into an EMPTY repository: a failed first push is retried, a used main is never touched.
git remote add gitea "$GITEA_URL/$ADMIN_USER/$REPO.git" 2> /dev/null ||
    git remote set-url gitea "$GITEA_URL/$ADMIN_USER/$REPO.git"
if api "$GITEA_URL/api/v1/repos/$ADMIN_USER/$REPO" | jq -e '.empty' > /dev/null; then
    auth=$(printf '%s:%s' "$ADMIN_USER" "$TOKEN" | base64 | tr -d '\n')
    git -c http.extraHeader="Authorization: Basic $auth" push gitea HEAD:refs/heads/main
fi

# The socket's group as containers see it (also right on Docker Desktop); the Gitea image is local
docker_gid=$(docker run --rm --entrypoint stat -v /var/run/docker.sock:/var/run/docker.sock \
    "$(docker inspect -f '{{.Config.Image}}' gitea)" -c %g /var/run/docker.sock)

umask 077
cat > .env << ENV
GITEA_ADMIN_USER=$ADMIN_USER
GITEA_ADMIN_PASSWORD=$ADMIN_PASSWORD
GITEA_TOKEN=$TOKEN
DOCKER_GID=$docker_gid
ENV
echo "Done. Gitea and Jenkins login: $ADMIN_USER / $ADMIN_PASSWORD (saved in platform/.env)"
```

Команди:

```bash
chmod +x bootstrap.sh && ./bootstrap.sh
cat .env        # логін і пароль для Gitea та Jenkins
```

**Що має вийти.** Скрипт друкує логін і пароль. У Gitea з'явився репозиторій `incident-triage` з нашим кодом у `main`.

**Типова помилка.** Скрипт надсилає в Gitea поточний коміт лише тоді, коли створює репозиторій; повторний запуск нічого не надсилає. Якщо зміни з попереднього блоку не злиті в `main`, їх там не буде.

#### Крок 4.3. Jenkins як код: образ, плагіни, конфігурація

Плагіни ставляться під час збірки образу, налаштування і завдання описані в `casc.yaml`. У вебінтерфейсі ми нічого не налаштовуємо, лише дивимося.

Файл `platform/jenkins/Dockerfile`:

```dockerfile
# Jenkins with everything defined in files: plugins, configuration and jobs.
FROM jenkins/jenkins:lts-jdk21

USER root
RUN apt-get update && apt-get install -y --no-install-recommends curl jq \
    && rm -rf /var/lib/apt/lists/*
# Docker CLI with the compose and buildx (BuildKit) plugins; the daemon is the host's
COPY --from=docker:cli /usr/local/bin/docker /usr/local/bin/docker
COPY --from=docker:cli /usr/local/libexec/docker/cli-plugins /usr/local/libexec/docker/cli-plugins
RUN docker --version && docker compose version && docker buildx version
USER jenkins

# Plugins are resolved when the image is built: starts of one image are identical, but a rebuild
# picks up newer plugins and base images (nothing here is pinned)
COPY --chown=jenkins:jenkins plugins.txt /usr/share/jenkins/ref/plugins.txt
RUN jenkins-plugin-cli -f /usr/share/jenkins/ref/plugins.txt

# Configuration as Code instead of the setup wizard
COPY casc.yaml /usr/share/jenkins/casc.yaml
ENV CASC_JENKINS_CONFIG=/usr/share/jenkins/casc.yaml \
    JAVA_OPTS=-Djenkins.install.runSetupWizard=false
```

Файл `platform/jenkins/plugins.txt`:

```text
# Unpinned: each image build installs the latest versions
configuration-as-code
job-dsl
gitea
workflow-aggregator
timestamper
```

Файл `platform/jenkins/casc.yaml`:

```yaml
# Jenkins Configuration as Code: applied on every start. ${VAR} values come from the environment.
jenkins:
  systemMessage: "Incident Triage CI/CD/CT: configured as code, do not edit in the UI"
  numExecutors: 1   # one build at a time: deployments to the shared stack never overlap
  securityRealm:
    local:
      allowsSignup: false
      users:
        - id: "${JENKINS_ADMIN_ID}"
          password: "${JENKINS_ADMIN_PASSWORD}"
  authorizationStrategy:
    loggedInUsersCanDoAnything:
      allowAnonymousRead: false

credentials:
  system:
    domainCredentials:
      - credentials:
          - giteaAccessToken:
              scope: GLOBAL
              id: gitea-token
              description: "Gitea API token (written by bootstrap.sh)"
              token: "${GITEA_TOKEN}"

unclassified:
  # Webhook URLs are built from this; Gitea reaches Jenkins by container name
  location:
    url: "http://jenkins:8080/"
  giteaServers:
    servers:
      - displayName: gitea
        serverUrl: "http://gitea:3000"       # how Jenkins reaches Gitea
        aliasUrl: "http://localhost:3000"    # how Gitea names itself in webhook payloads (ROOT_URL)
        manageHooks: true                    # Jenkins creates the repository webhook itself
        credentialsId: gitea-token

# Job DSL: one multibranch job that discovers pull requests only (no branch builds)
jobs:
  - script: |
      multibranchPipelineJob('incident-triage') {
        branchSources {
          branchSource {
            source {
              giteaSCMSource {
                id('incident-triage')
                serverUrl('http://gitea:3000')
                repoOwner('${GITEA_ADMIN_USER:-ci-admin}')
                repository('incident-triage')
                credentialsId('gitea-token')
                traits {
                  giteaPullRequestDiscovery {
                    strategyId(2)   // build the PR head as pushed
                  }
                }
              }
            }
          }
        }
      }
```

Команди:

```bash
docker compose up -d --build jenkins
docker compose logs -f jenkins     # до рядка «Jenkins is fully up and running»
```

**Що має вийти.** На http://localhost:8080 після входу видно завдання `incident-triage`. У Gitea: репозиторій → Settings → Webhooks з'явився hook на `http://jenkins:8080/gitea-webhook/post`.

**Типова помилка.** Якщо webhook не з'явився, Jenkins стартував без токена: перевірте, що `bootstrap.sh` виконано до запуску Jenkins і `.env` не порожній.


**Час.** Під час перевірки на GitHub-runner'і Gitea разом із `bootstrap.sh` піднялися за 10 секунд, образ Jenkins зібрався і стартував за 40. Це швидка мережа дата-центру: в аудиторії збірка образу Jenkins із плагінами може тривати кілька хвилин. Якщо образ зібрано напередодні, блок вкладається у 15 хвилин, і запас піде на блок 5.


**Якщо щось пішло не так.**

- Jenkins не бачить Docker (`permission denied` на сокеті): у `.env` неправильний `DOCKER_GID`. Перевірте `stat -c %g /var/run/docker.sock` і перезапустіть `docker compose up -d jenkins`.
- Webhook не створився: перезапустіть Jenkins після `bootstrap.sh` або натисніть у завданні «Scan Multibranch Pipeline Now».
- Повне скидання платформи: `docker compose down -v`, видалити `.env`, почати блок з початку. Це теж демонстрація конфігурації як коду.


### Блок 5. Демо 4. Jenkinsfile: CI → CT → поріг → CD (40 хв)


**Мета.** Один файл описує весь шлях: збірка і тести, навчання, збереження моделі на хості, поріг якості, розгортання і перевірка.


**Що сказати.**

- Каркас: `agent`, `options`, `environment`, `stages`, `post`. Зупиніться на `TAG` і `MODEL_DIR`: одна версія для образів і моделі, каталог на хості.
- Перший запуск присвятіть webhook: відкрийте поруч Gitea (Recent Deliveries) і Jenkins. Студенти мають побачити, що збірка стартувала від події, а не від кнопки.
- CT: скажіть уголос, що навчає той самий образ, який щойно пройшов тести. Покажіть каталог на хості командою `ls` у терміналі хоста, а не в Jenkins.
- Quality gate: розберіть рядок із `jq`. Запитайте, де має зберігатися число 0.90 і хто має право його змінювати. Правильна відповідь: у репозиторії, через pull request.
- CD: це та сама команда, що й у блоці 2. Наголосіть на `--wait` і на тому, що каталог моделі підключається лише для читання.
- Smoke test: один запит через nginx перевіряє весь ланцюжок, друга перевірка звіряє версію моделі. Без неї можна «успішно» розгорнути стару версію.
- Після третьої збірки відкрийте застосунок і покажіть версію `PR-1-3` в інтерфейсі. Це момент, заради якого було все заняття.


#### Крок 5.1. Jenkinsfile: каркас і етап CI, перший pull request у Gitea

Починаємо з найменшого робочого pipeline і одразу перевіряємо головне: чи запускає його webhook.

Файл `Jenkinsfile` (крок 1: каркас і етап CI):

```groovy
// CI/CD/CT for Incident Triage. Jenkins drives the HOST Docker daemon through the mounted socket,
// so every path in `docker run -v` and in compose is a host path.
// Lecture shortcut: the head of an unmerged pull request is deployed to the only environment and
// main is never built. In production the PR is only gated; deployments come from main.
pipeline {
    agent any
    options {
        timestamps()
        disableConcurrentBuilds()   // one build at a time per pull request (each PR is its own job)
        timeout(time: 60, unit: 'MINUTES')
    }
    environment {
        TAG = "${BRANCH_NAME}-${BUILD_NUMBER}"    // one tag for all artifacts of this build
        MODEL_DIR = "/opt/mlops/models/${TAG}"    // same path on the host and in Jenkins
        MIN_ACCURACY = '0.90'
        BUILDKIT_PROGRESS = 'plain'               // full build and test output in the log
    }
    stages {
        stage('CI') {
            steps {
                // Test target first; the final image reuses its cached build stage (build once)
                sh '''
                    for svc in backend ai-service; do
                        docker build --target test "$svc"
                        docker build -t "incident-triage/$svc:$TAG" "$svc"
                    done
                    docker build -t "incident-triage/frontend:$TAG" frontend
                '''
            }
        }
    }
}
```

Команди:

```bash
cd ..        # корінь репозиторію
git checkout -b pipeline
git add . && git commit -m "Add platform and Jenkinsfile with CI stage"
git config credential.helper 'cache --timeout=7200'   # логін і пароль з platform/.env спитають один раз
git push -u gitea pipeline
# Gitea: New Pull Request, pipeline → main
```

**Що має вийти.** За кілька секунд у Jenkins з'являється збірка `PR-1 #1`. У Gitea в історії webhook видно доставку з кодом 200. Збірка проходить тести двох сервісів і збирає три образи з тегом `PR-1-1`.

**Типова помилка.** Збірка не стартувала: відкрийте в Gitea Settings → Webhooks → Recent Deliveries. Код не 200 покаже причину; найчастіша це обмеження `ALLOWED_HOST_LIST`.

#### Крок 5.2. Етапи CT і Quality gate

Навчає той самий образ, що пройшов тести. Модель пишеться в каталог хоста з назвою збірки; поріг вирішує, чи йти далі.

Файл `Jenkinsfile` (додати після етапу CI):

```groovy
        stage('CT') {
            steps {
                // Docker creates $MODEL_DIR owned by root: step 1 gives it to the app user,
                // step 2 trains as that user. Downloads stay in the triage-cache volume.
                sh '''
                    docker run --rm --user 0 --entrypoint install -v "$MODEL_DIR:/model" \
                        "incident-triage/ai-service:$TAG" -d -o app -g app /model
                    docker run --rm -v "$MODEL_DIR:/model" -v triage-cache:/cache \
                        -e TRIAGE_MODEL_VERSION="$TAG" \
                        "incident-triage/ai-service:$TAG" train
                '''
            }
        }
        stage('Quality gate') {
            steps {
                sh '''
                    cat "$MODEL_DIR/metrics.json"; echo
                    jq -e --argjson min "$MIN_ACCURACY" '.accuracy >= $min' "$MODEL_DIR/metrics.json" > /dev/null || {
                        echo "Quality gate FAILED: accuracy is below $MIN_ACCURACY, not deploying"; exit 1; }
                '''
            }
        }
```

Команди:

```bash
git commit -am "Add CT stage and quality gate" && git push
# webhook запускає PR-1 #2; після збірки на хості:
ls -l /opt/mlops/models/PR-1-2
cat /opt/mlops/models/PR-1-2/metrics.json
```

**Що має вийти.** У консолі Jenkins надруковано `metrics.json` з точністю 1.0, етап Quality gate зелений. На хості є каталог `/opt/mlops/models/PR-1-2` з двома файлами.

**Типова помилка.** Шлях у `-v` це шлях на хості. Якщо каталог шукати всередині контейнера Jenkins за іншим шляхом, його там не буде: тому в `platform/compose.yaml` каталог підключено за тим самим шляхом.

#### Крок 5.3. Етапи CD і Smoke test

Розгортання це та сама команда compose, що й у блоці 2, тільки з тегом і каталогом моделі цієї збірки. Smoke test підтверджує, що працює саме ця версія.

Файл `Jenkinsfile` (додати після Quality gate):

```groovy
        stage('CD') {
            steps {
                // TAG and MODEL_DIR come from the environment; --wait blocks until all are healthy.
                // From here the new version is live: a red build now is an outage, with no automatic
                // rollback (the previous tag's images and model directory are still there).
                sh 'docker compose -f compose.yaml up -d --wait'
            }
        }
        stage('Smoke test') {
            steps {
                // Inside the compose network, through nginx: frontend -> backend -> ai-service
                sh '''
                    api() { docker compose -f compose.yaml exec -T frontend curl -fsS "$@"; }
                    incident=$(api -X POST -H 'Content-Type: application/json' \
                        -d '{"title":"Replica lag","description":"The read replica of the orders database is twenty minutes behind the primary"}' \
                        http://127.0.0.1:8080/api/incidents)
                    model=$(api http://127.0.0.1:8080/api/model)
                    echo "$incident"; echo "$model"
                    echo "$incident" | jq -e '.category != "UNCLASSIFIED"' > /dev/null || {
                        echo "Smoke test FAILED: the incident was not classified"; exit 1; }
                    echo "$model" | jq -e --arg tag "$TAG" '.modelVersion == $tag' > /dev/null || {
                        echo "Smoke test FAILED: the deployed model is not $TAG"; exit 1; }
                '''
            }
        }
```

Команди:

```bash
git commit -am "Add CD stage and smoke test" && git push
# після збірки PR-1 #3:
docker compose ps
curl -s localhost:8081/api/model
```

**Що має вийти.** Усі п'ять етапів зелені. На http://localhost:8090 позначка моделі показує `PR-1-3`. Після цього зливаємо pull request у Gitea.

**Типова помилка.** Якщо етап CD завис на очікуванні healthy, дивіться `docker compose logs ai-service`: зазвичай каталог моделі недоступний для читання.


**Час.** Три збірки поспіль. Під час перевірки на GitHub-runner'і перша збірка в Jenkins (холодний кеш) тривала 2–3 хвилини: CI 84–125 секунд, CT 7–9, CD близько 23, smoke test близько секунди. Друга, з теплим кешем, тривала близько 40 секунд. На ноутбуці в мережі аудиторії перша збірка буде довшою. Пояснюйте наступний етап, поки виконується попередня збірка.


**Якщо щось пішло не так.**

- Якщо часу мало, об'єднайте кроки 5.2 і 5.3 в один коміт: вставте чотири етапи разом і запустіть одну збірку.
- Збірка впала на CI через мережу (завантаження залежностей): натисніть у Jenkins «Replay» або зробіть порожній коміт `git commit --allow-empty -m retry && git push`.
- Якщо Jenkins зовсім не запрацював, виконайте ті самі етапи без нього: `../lecturer/verify/verify.sh .` робить те саме, що Jenkinsfile, і друкує PASS/FAIL для кожного етапу.


**Запитання до аудиторії.** Що буде з попередньою версією застосунку, якщо етап CD впаде посередині?

*Очікувана відповідь.* Образи і каталог моделі попередньої версії нікуди не зникли: `TAG=попередній MODEL_DIR=... docker compose up -d` повертає її за секунди. У production цей крок теж автоматизують.


### Блок 6. Замкнений цикл: два pull request'и (15 хв)


**Мета.** Перевіряємо pipeline двома змінами даних: одна має дійти до користувача, друга має бути зупинена.


**Що сказати.**

- Перший сценарій: зверніть увагу, що змінено лише файл даних. Запитайте, які етапи виконуватимуться. Усі: pipeline не знає, код це чи дані.
- Поки збірка йде, поверніться до метрик DORA: виміряйте час від `git push` до нової версії в інтерфейсі й порівняйте з оцінкою ручного процесу з блоку 1.
- Другий сценарій: перед запуском попросіть студентів передбачити, на якому етапі зупиниться pipeline. Частина скаже «на тестах». Тести зелені, бо код не змінювався.
- Після червоного порогу покажіть три речі: застосунок працює на попередній версії; каталог поганої моделі лежить на диску; у `metrics.json` видно, що постраждали саме категорії DATABASE і NETWORK.
- Підсумок блоку: звичайний CI захищає від поганого коду, CT із порогом захищає від поганих даних.


#### Крок 6.1. Добрий pull request: більше навчальних даних

Змінюємо лише дані. Код не чіпаємо, але pipeline перенавчає модель і розгортає її.

Команди:

```bash
git checkout main && git pull gitea main
git checkout -b more-data
tail -n +2 ../lecturer/props/extra-train.csv >> ai-service/data/train.csv
git commit -am "Add 20 labelled incidents" && git push -u gitea more-data
# Gitea: New Pull Request → чекаємо збірку PR-2 #1
curl -s localhost:8081/api/model
```

**Що має вийти.** Збірка зелена. `modelVersion` дорівнює `PR-2-1`, `trainSize` зріс зі 150 до 170. В інтерфейсі нова версія моделі. Від `git push` до оновленого застосунку минуло кілька хвилин без жодної ручної дії.

#### Крок 6.2. Поганий pull request: зіпсовані мітки

Імітуємо помилку в даних: усі приклади про бази даних позначено як мережеві. Тести коду цього не бачать.

Команди:

```bash
git checkout main && git checkout -b relabel
sed -i 's/^DATABASE,/NETWORK,/' ai-service/data/train.csv
git commit -am "Relabel database incidents" && git push -u gitea relabel
# Gitea: New Pull Request → чекаємо збірку PR-3 #1
curl -s localhost:8081/api/model      # версія не змінилася
```

**Що має вийти.** Етап CI зелений, CT зелений, Quality gate червоний: точність 0,78 при порозі 0,90. Етапи CD і Smoke test не виконувалися. Застосунок і далі працює на `PR-2-1`. Pull request закриваємо без злиття.

**Типова помилка.** Каталог `/opt/mlops/models/PR-3-1` з поганою моделлю лишився на диску навмисно: його `metrics.json` показує, які саме категорії постраждали.


**Час.** Обидві збірки йдуть з теплим кешем і тривають менше хвилини кожна. Коли змінено лише `train.csv`, етап тестів береться з кешу BuildKit і завершується за секунди: код не змінювався, тож це правильно. Скажіть про це вголос, бо студенти чекатимуть повторного запуску тестів. Якщо час підтискає, залиште лише другий сценарій: він важливіший.


**Запитання до аудиторії.** Тести коду в другому pull request зелені. Чому ж зміну зупинено?

*Очікувана відповідь.* Тому що зіпсували не код, а дані. Звичайний CI цього не бачить. Саме для таких змін існують CT і поріг якості: вони перевіряють результат навчання.


### Блок 7. Підсумок і практичний проект № 4 (10 хв)


**Мета.** Що саме ми побудували, чим це відрізняється від production і як сьогоднішнє демо лягає на практичний проект.


**Що сказати.**

- Поверніться до переліку ручних кроків із блоку 0 і викресліть їх по одному.
- Таблиця рівнів практичного проекту № 4: пройдіть по рядках і назвіть, який блок заняття є зразком для кожного рівня. Наголосіть, що у проекті студенти обирають власний застосунок і мову.
- Таблиця «демо проти production» чесно показує, чого на стенді немає. Не поспішайте: це відповідь на запитання «а як у справжніх компаніях».
- Контрольні запитання робіть разом; пояснення під кожним відкривається після відповіді.


**Що сказати чесно: де стенд відступає від production.**

- Jenkins керує Docker хоста через сокет: хто може змінити Jenkinsfile, той має права root на цій машині. У production збирають на ізольованих одноразових агентах.
- Збірки виконуються на самому контролері Jenkins і бачать його секрети; пароль у Gitea і Jenkins один, токен має всі права. У production це окремі агенти, сховище секретів і токени з вузькими правами.
- Реєстру образів немає: образи лежать лише на цій машині під локальними тегами. У production образ один раз надсилають у реєстр і розгортають за дайджестом.
- Pipeline розгортає голову незлитого pull request у єдине середовище і ніколи не збирає `main`; pull request може змінити навіть власний поріг. У production pull request лише перевіряють, а розгортають із `main` після ревю.
- Відкату немає: щойно почався етап CD, нова версія вже працює, і червоний smoke test означає, що збій уже стався. Попередні образи й каталог моделі при цьому цілі.
- Версії плавають: теги дій GitHub, базові образи, Jenkins і плагіни, модель ембеддингів, яку завантажує Spring AI. У production їх фіксують, а модель зберігають як версіонований артефакт.


## 4. Визначення: пояснення і приклади з production

Кожен термін подано однаково: **визначення** (те, що можна продиктувати), **простими словами** (як пояснити студенту, який бачить це вперше), **із практики** (реальний випадок) і **де це в демо**. Позначка ✔ біля прикладу означає, що цифри звірено з джерелом зі списку наприкінці; приклади без позначки наведено за публічними розповідями компаній, перед лекцією варто переглянути першоджерело.

### 4.1. Continuous Integration (CI)

**Визначення.** Практика розробки, за якої кожен учасник команди зливає свої зміни в спільну гілку щонайменше раз на день, а кожне злиття автоматично перевіряється збіркою і тестами.

**Простими словами.** Проблеми інтеграції ростуть швидше, ніж обсяг незлитого коду. Два дні окремої роботи двох людей дають конфлікт, який розв'язується за хвилини; два місяці дають тиждень «інтеграційного пекла». CI робить інтеграцію настільки частою, що вона перестає бути подією. Ключове слово тут не «сервер», а «практика»: Jenkins без частих злиттів це просто запуск тестів за розкладом.

**Із практики.** Google тримає майже весь код в одному репозиторії; кожна зміна перед злиттям проходить автоматичні тести всіх залежних проектів. Без цього десятки тисяч інженерів не змогли б змінювати спільний код щодня. Протилежний приклад знайомий кожному, хто бачив «заморожування коду» на місяць перед релізом: саме його CI і прибирає.

**Де в демо.** Блок 3 (GitHub Actions на кожен pull request) та етап `CI` у Jenkinsfile.

### 4.2. Trunk-based development

**Визначення.** Модель роботи з гілками, де є одна головна гілка, а гілки під задачі живуть години або кілька днів і зливаються малими порціями.

**Простими словами.** CI неможлива з гілками, що живуть місяцями: вони за визначенням не інтегровані. Незавершену функцію ховають не в гілці, а за прапорцем (feature flag).

**Із практики.** Дослідження DORA рік за роком показують, що команди з найкращими показниками постачання тримають не більше трьох активних гілок і зливають їх щонайменше раз на день. Facebook і Google працюють саме так.

**Де в демо.** Усі зміни йдуть короткими гілками через pull request у `main`.

### 4.3. Continuous Delivery

**Визначення.** Здатність у будь-який момент безпечно і швидко випустити в production будь-яку зміну, що пройшла pipeline. Рішення про випуск ухвалює людина.

**Простими словами.** Головна гілка завжди у стані «можна випускати». Випуск це натискання кнопки, а не проект на два тижні. Кнопку може натискати бізнес: наприклад, чекати на маркетингову кампанію.

**Із практики.** У 2011 році на конференції Velocity Amazon розповіла, що викладка в production відбувається в середньому кожні 11,6 секунди. Це можливо лише тоді, коли викладка є рутинною автоматичною операцією з малим обсягом змін.

**Де в демо.** Якби між порогом якості та етапом `CD` стояв крок `input` (підтвердження людиною), це була б саме Delivery.

### 4.4. Continuous Deployment

**Визначення.** Continuous Delivery без ручного кроку: кожна зміна, що пройшла всі автоматичні перевірки, потрапляє до користувачів.

**Простими словами.** Людину замінюють перевірки. Тому Deployment вимагає значно більшої довіри до тестів, порогів і моніторингу, ніж Delivery.

**Із практики.** Etsy на початку 2010-х перейшла від болісних релізів раз на кілька тижнів до десятків викладок на день; новий інженер викладав зміну в production у перший робочий день. Умовою були швидкі тести, прапорці функцій і графіки, на яких видно наслідки кожної викладки.

**Де в демо.** Наш Jenkinsfile: після порогу якості та smoke test застосунок оновлюється сам.

### 4.5. Deployment pipeline

**Визначення.** Автоматизований шлях зміни від коміту до production, поділений на етапи; кожен наступний етап дорожчий і запускається лише після успіху попереднього.

**Простими словами.** Конвеєр із контролем якості після кожної операції. Дешеві перевірки (компіляція, модульні тести) стоять першими й відсіюють більшість помилок за хвилини; дорогі (навчання, розгортання) виконуються тільки для змін, які цього варті.

**Із практики.** Netflix побудувала на цій ідеї Spinnaker: типовий pipeline там це «спекти» образ, розгорнути на малу частку трафіку, автоматично порівняти метрики зі старою версією, і лише потім розгорнути всюди.

**Де в демо.** Порядок етапів у Jenkinsfile: CI → CT → поріг якості → CD → smoke test.

### 4.6. Continuous Training (CT)

**Визначення.** Автоматичне перенавчання моделі та подача нової версії. Властивість, якої немає у звичайному ПЗ і яка відрізняє MLOps від DevOps.

**Простими словами.** Код змінюється, коли його змінює програміст. Модель «псується» сама: світ змінюється, а вона лишається знімком минулого. Тому, крім зміни коду, перенавчання запускають нові дані, розклад і сигнал моніторингу про падіння якості. Результат CT це не «модель навчилася», а «з'явився новий версіонований артефакт із виміряною якістю».

**Із практики.** Uber описала платформу Michelangelo: моделі, наприклад прогноз часу доставки в Uber Eats, перенавчаються регулярно, кожна версія зберігається з метриками, а розгортання відбувається після автоматичної оцінки. Без цього сотні моделей довелося б оновлювати вручну.

**Де в демо.** Етап `CT`: контейнер ai-service у режимі `train` пише модель у `/opt/mlops/models/<TAG>`. Тригер у нас один, pull request; про інші тригери треба сказати словами.

### 4.7. Рівні зрілості MLOps ✔

**Визначення.** Шкала Google: рівень 0, усе вручну (ноутбук, ручна передача моделі); рівень 1, автоматизований pipeline навчання, тобто CT; рівень 2, автоматизовані CI/CD для самого pipeline навчання.

**Простими словами.** На рівні 0 модель у production оновлюють кілька разів на рік, і кожне оновлення це ручна праця. На рівні 1 перенавчання робить машина. На рівні 2 зміна коду навчання сама проходить тести й потрапляє в роботу.

**Із практики.** Більшість команд, які «мають модель у production», перебувають на рівні 0: дата-саєнтист навчає модель у ноутбуці й передає файл розробникам. Перше ж термінове перенавчання (змінився формат даних, з'явилася нова категорія) перетворюється на аврал.

**Де в демо.** Ми показуємо рівень 2 у мініатюрі: зміна даних або коду в pull request сама доходить до нової моделі в роботі.

### 4.8. Pipeline as code

**Визначення.** Опис pipeline зберігається в репозиторії разом із кодом, версіонується і проходить ревю.

**Простими словами.** Якщо pipeline «наклацаний» у вебінтерфейсі, ніхто не знає, хто і коли його змінив, його не можна відкотити і не можна відтворити на іншому сервері. Файл у репозиторії розв'язує всі три проблеми.

**Із практики.** У січні 2023 року CircleCI після інциденту безпеки попросила всіх клієнтів негайно замінити всі секрети. Команди, у яких pipeline і перелік секретів були описані кодом, зробили це за години; ті, хто налаштовував усе руками, шукали секрети тижнями.

**Де в демо.** `.github/workflows/ci.yaml`, `Jenkinsfile`, а також `casc.yaml` і `plugins.txt` для самого Jenkins.

### 4.9. Артефакт і принцип «збери один раз» ✔

**Визначення.** Артефакт це незмінний результат збірки (образ, jar, файл моделі). Його збирають один раз і той самий екземпляр просувають через усі етапи та середовища.

**Простими словами.** Якщо для production зібрати «те саме ще раз», це вже не те саме: інші версії залежностей, інший час, інша машина. Тестували одне, розгорнули інше.

**Із практики.** 1 серпня 2012 року Knight Capital вручну розгортала нову версію на восьми серверах; на один сервер код не скопіювали. Старий код на ньому сприйняв нові повідомлення по-своєму і за 45 хвилин надіслав мільйони помилкових заявок. Збитки перевищили 440 млн доларів, компанію невдовзі продали. Автоматичне розгортання одного артефакту на всі сервери з перевіркою версії зробило б таку помилку неможливою.

**Де в демо.** Образ ai-service із тегом `TAG` проходить тести, навчає модель і потім розгортається. Ніде не перезбирається.

### 4.10. Незмінні версії та теги

**Визначення.** Кожен артефакт має унікальний ідентифікатор, який ніколи не вказує на інший вміст.

**Простими словами.** `latest` це не версія, а вказівник, який сьогодні показує на одне, а завтра на інше. Відкотитися на «попередній latest» неможливо.

**Із практики.** У березні 2016 року автор зняв з npm пакет left-pad з 11 рядків коду, і збірки тисяч проектів, включно з Babel і React, зламалися за кілька хвилин. Урок той самий: залежність, яку можна змінити або прибрати ззовні, робить вашу збірку невідтворюваною.

**Де в демо.** `TAG = PR-<номер>-<збірка>` для образів і каталогу моделі; каталоги в `/opt/mlops/models` не перезаписуються.

### 4.11. Образ контейнера і багатоетапна збірка

**Визначення.** Образ це незмінний шаблон файлової системи разом із командою запуску. Багатоетапна збірка використовує кілька проміжних образів і переносить у фінальний лише потрібне.

**Простими словами.** Для збірки потрібні JDK, Maven і вихідний код; для роботи лише JRE і один jar. Усе зайве у фінальному образі це зайві мегабайти і зайві вразливості.

**Із практики.** Під час Log4Shell у грудні 2021 року команди з малими образами та переліком їхнього вмісту (SBOM) знаходили вразливі сервіси за години. Команди з образами «на всякий випадок усе» перевіряли вручну тижнями.

**Де в демо.** Етапи `build`, `test`, `runtime` у Dockerfile кожного Java-сервісу.

### 4.12. Поріг якості (quality gate) ✔

**Визначення.** Автоматична умова між етапами pipeline, яка зупиняє його, якщо виміряний показник гірший за встановлену межу.

**Простими словами.** Рішення «можна далі» ухвалює не людина, яка поспішає додому, а умова, записана в коді. Поріг корисний рівно настільки, наскільки правильна перевірка за ним: поріг із помилкою дає хибну впевненість.

**Із практики.** 19 липня 2024 року CrowdStrike випустила оновлення конфігурації для Falcon. Автоматичний валідатор мав помилку і пропустив файл із некоректними даними; оновлення розійшлося на всі машини одразу, без поступового розгортання. Близько 8,5 млн комп'ютерів Windows перестали завантажуватися, зупинилися авіакомпанії та лікарні. Тут зійшлися два уроки: перевірку за порогом теж треба тестувати, і навіть після порогу не можна розгортати всім одночасно.

**Де в демо.** Етап `Quality gate`: `jq` порівнює `accuracy` з `MIN_ACCURACY`. Другий сценарій блоку 6 показує спрацювання.

### 4.13. Webhook

**Визначення.** HTTP-запит, який система сама надсилає на заздалегідь указану адресу, коли в ній відбувається подія.

**Простими словами.** Не «дзвонити щохвилини й питати, чи є новини», а «залишити номер і чекати дзвінка». Реакція миттєва, і немає зайвого навантаження.

**Із практики.** Документація Jenkins прямо радить webhook замість опитування репозиторію: за сотень завдань опитування раз на хвилину створює тисячі порожніх запитів і затримку до хвилини на кожну збірку. Зворотний бік: адреса приймача має бути доступна відправнику і захищена (секретом або мережею).

**Де в демо.** Gitea → `http://jenkins:8080/gitea-webhook/post`; історія доставок у налаштуваннях репозиторію.

### 4.14. Власні агенти збірки (self-hosted)

**Визначення.** Машини, на яких виконуються завдання pipeline і які належать вам, а не постачальнику CI.

**Простими словами.** Хмарний runner зручний, але він чужий: туди треба везти дані, він не бачить вашу внутрішню мережу і коштує грошей за хвилину.

**Із практики.** Банки та медичні компанії часто не мають права виносити дані для навчання за межі своєї інфраструктури; команди, що навчають на GPU, платять у хмарному CI в рази більше, ніж коштує власна відеокарта. Типове рішення гібридне: швидкі перевірки коду в хмарі, навчання і розгортання на своїх агентах. Наше демо повторює саме цю схему.

**Де в демо.** GitHub Actions (блок 3) проти Jenkins на власній машині (блоки 4–5).

### 4.15. Конфігурація як код (Configuration as Code)

**Визначення.** Стан інструмента (плагіни, користувачі, з'єднання, завдання) описано файлами в репозиторії, з яких його можна відтворити автоматично.

**Простими словами.** Сервер CI, налаштований руками, це «сніжинка»: другого такого немає, і якщо він зламається, ніхто не пам'ятає, як його зібрати.

**Із практики.** 31 січня 2017 року інженер GitLab.com випадково видалив каталог робочої бази даних. З'ясувалося, що з п'яти механізмів резервного копіювання не спрацював жоден; втрачено близько шести годин даних. Відновлення, яке ніколи не перевіряли, не є відновленням. Інфраструктуру, описану кодом, перевіряють просто: регулярно знищують і піднімають заново.

**Де в демо.** `platform/jenkins/plugins.txt` і `casc.yaml`: Jenkins можна видалити разом із томом і підняти знову однією командою.

### 4.16. Docker поза Docker (Docker-outside-of-Docker)

**Визначення.** Схема, за якої контейнер отримує сокет демона Docker хостової машини і керує сусідніми контейнерами, а не вкладеними.

**Простими словами.** Jenkins не запускає контейнери «всередині себе»; він просить про це Docker хоста. Звідси два наслідки. Шляхи в `-v` це шляхи хоста. І той, хто має доступ до сокета, має права root на хості: достатньо запустити контейнер із підключеним кореневим диском.

**Із практики.** У 2020 році угруповання TeamTNT масово зламувало сервери з відкритим у мережу API Docker і запускало на них майнери. Доступ до демона Docker рівнозначний повному контролю над машиною. Тому в production збирають образи без демона (BuildKit у непривілейованому режимі, Kaniko) на одноразових агентах.

**Де в демо.** `platform/compose.yaml`: рядок із `/var/run/docker.sock`. Обов'язково проговорити, що це компроміс навчального стенда.

### 4.17. Healthcheck і готовність

**Визначення.** Перевірка, якою платформа з'ясовує, чи контейнер справді здатний обслуговувати запити, а не просто запущений.

**Простими словами.** Процес стартував за секунду, а модель вантажиться ще десять. Якщо весь цей час слати запити, користувачі отримають помилки. Healthcheck каже: «ще ні» або «вже можна».

**Із практики.** Найчастіша причина помилок 502 під час викладки в Kubernetes це застосунок без перевірки готовності: балансувальник шле трафік у под, який ще не завантажив конфігурацію чи модель.

**Де в демо.** `HEALTHCHECK` у Dockerfile, `depends_on: condition: service_healthy` і `docker compose up --wait`. ai-service повертає 503, поки модель не завантажена.

### 4.18. Smoke test

**Визначення.** Мінімальна перевірка одразу після розгортання, яка підтверджує, що система працює на головному сценарії.

**Простими словами.** Назва походить від перевірки електроніки: увімкнули, диму немає, можна тестувати далі. Це не заміна тестам, а відповідь на одне запитання: «чи не зламали ми все цією викладкою?»

**Із практики.** 4 жовтня 2021 року Facebook, Instagram і WhatsApp зникли з мережі приблизно на шість годин: команда під час планових робіт від'єднала магістральну мережу, а інструмент, що мав перевіряти такі команди, через помилку її пропустив. Перевірка одразу після зміни з автоматичним відкатом скоротила б збій до хвилин.

**Де в демо.** Етап `Smoke test`: створити інцидент через backend і звірити версію моделі.

### 4.19. Відкат (rollback) ✔

**Визначення.** Повернення системи до попередньої версії, що працювала.

**Простими словами.** Найшвидший спосіб усунути збій після викладки це не шукати причину, а повернути попереднє. Причину шукають потім, у спокої. Для цього попередній артефакт має лежати цілим, а відкат має бути однією командою, яку вже пробували.

**Із практики.** 2 липня 2019 року Cloudflare розгорнула нове правило мережевого екрана на всю мережу одразу. Регулярний вираз у ньому зайняв процесори на всіх серверах, і сайти клієнтів 27 хвилин віддавали помилку 502. Зупинили збій глобальним вимкненням правила. Після цього для правил запровадили поступове розгортання, якого до того не було.

**Де в демо.** Каталоги `/opt/mlops/models/<TAG>` та образи з тегами зберігаються; відкат це `TAG=<попередній> MODEL_DIR=... docker compose up -d`.

### 4.20. Стратегії розгортання

**Визначення.** Способи заміни старої версії новою: rolling (екземпляри по черзі), blue-green (два повні середовища і перемикання трафіку), canary (нова версія спершу для малої частки користувачів).

**Простими словами.** Усі три відповідають на одне запитання: як обмежити шкоду, якщо нова версія погана. Наш `compose up` це найпростіший варіант, «зупинили старе, запустили нове», з короткою перервою.

**Із практики.** Після інциденту 2024 року CrowdStrike запровадила поетапне розгортання оновлень: спершу власні машини, потім ранні користувачі, потім усі. Для моделей canary особливо корисний: нову модель порівнюють зі старою на справжньому трафіку.

**Де в демо.** Лише словами, у підсумковій таблиці «демо проти production».

### 4.21. Артефакт моделі та реєстр моделей

**Визначення.** Артефакт моделі це файли, достатні для отримання прогнозів, разом із метаданими: версія, дані, метрики, час. Реєстр моделей це сховище таких артефактів з історією та статусами.

**Простими словами.** На запитання «яка модель зараз працює, на чому її навчено і яку точність вона мала» має відповідати система, а не пам'ять колеги.

**Із практики.** Типова аварія без реєстру: модель у production поводиться дивно, а відтворити її неможливо, бо ніхто не знає, з якої версії даних і з якими параметрами її навчили. Інструменти на кшталт MLflow з'явилися саме через це.

**Де в демо.** Каталог `/opt/mlops/models/<TAG>` з `vector-store.json` і `metrics.json` це реєстр моделей у мініатюрі; інтерфейс показує версію і точність.

### 4.22. Дрейф даних і старіння моделі

**Визначення.** Дрейф це зміна розподілу реальних даних відносно навчальних; унаслідок нього якість моделі падає без жодних змін у коді.

**Простими словами.** Модель це фотографія світу на момент навчання. Світ рухається, фотографія ні.

**Із практики.** Zillow купувала будинки за ціною, яку прогнозувала модель. У 2021 році ринок різко змінився, модель систематично переоцінювала житло; компанія списала понад 300 млн доларів за один квартал, закрила напрям і скоротила близько чверті працівників. Автоматичне перенавчання разом із порогом якості та моніторингом призначені саме для того, щоб помітити таке раніше.

**Де в демо.** Блок 6: погані дані в pull request імітують ситуацію, коли модель після перенавчання стала гіршою.

### 4.23. Метрики DORA ✔

**Визначення.** П'ять показників ефективності постачання ПЗ. Пропускна здатність: change lead time, deployment frequency, failed deployment recovery time. Нестабільність: change fail rate, deployment rework rate.

**Простими словами.** Швидкість і стабільність не є компромісом: за даними DORA найкращі команди мають і те, й інше, бо малі часті зміни легше перевірити й відкотити.

**Із практики.** Звіти DORA (з 2014 року, десятки тисяч респондентів) стали галузевим стандартом: ці метрики вбудовано в GitLab, у Google Cloud та в інші платформи. Типова помилка це рахувати їх для окремих людей; це показники системи, а не працівника.

**Де в демо.** Запитати аудиторію: яким був change lead time для зміни в `train.csv` до pipeline і яким став після.

### 4.24. Найменші привілеї та секрети

**Визначення.** Кожен учасник процесу (токен, контейнер, користувач) має рівно ті права, які потрібні для його завдання. Секрети не зберігаються в коді й не потрапляють у логи.

**Простими словами.** Pipeline виконує чужий код: залежності, дії, плагіни. Питання не «чи зламають», а «що зловмисник зможе зробити з правами цього завдання».

**Із практики.** У 2021 році зловмисники змінили завантажувальний скрипт Codecov, і він два місяці надсилав їм змінні середовища з CI тисяч клієнтів, включно з токенами. У 2016 році в Uber витекли дані 57 млн користувачів, бо ключі до хмарного сховища лежали в приватному репозиторії на GitHub.

**Де в демо.** `permissions: contents: read` у workflow; непривілейований користувач в образах; токен Gitea передається Jenkins через змінну середовища, а не в `casc.yaml`.

### 4.25. Безпека ланцюга постачання ✔

**Визначення.** Захист усього, з чого складається ваш артефакт і pipeline: залежностей, базових образів, дій, плагінів, самого сервера збірки.

**Простими словами.** `uses: someone/action@v4` означає «виконай код, на який цей тег вказуватиме в момент запуску». Тег можна перевісити. Хеш коміту перевісити не можна.

**Із практики.** У березні 2025 року зловмисник переписав теги дії `tj-actions/changed-files` на шкідливий коміт; дія друкувала секрети в логи збірок. Нею користувалися понад 23 000 репозиторіїв. Не постраждали ті, хто посилався на дію за хешем коміту. Інший масштаб тієї ж проблеми це SolarWinds (2020): шкідливий код додали на сервері збірки, і підписане оновлення отримали близько 18 000 клієнтів.

**Де в демо.** Версії дій у workflow і плагінів у `plugins.txt`; сказати, що в production їх фіксують за хешем і оновлюють автоматично через Dependabot або Renovate.

### 4.26. Конфігурація через середовище

**Визначення.** Усе, що відрізняється між середовищами (адреси, шляхи, версії), передається застосунку ззовні, найчастіше змінними оточення, а не зашивається в артефакт.

**Простими словами.** Один образ, різні змінні. Якщо для іншого середовища треба перезбирати образ, принцип «збери один раз» порушено.

**Із практики.** Це третій із дванадцяти факторів методології Twelve-Factor App, сформульованої інженерами Heroku на досвіді тисяч застосунків. Найпоширеніше порушення це файл `application-prod.yml` із паролями всередині jar.

**Де в демо.** `TRIAGE_MODEL_DIR`, `TRIAGE_MODEL_VERSION`, `TRIAGE_AI_BASE_URL`: той самий образ ai-service працює і як тренер, і як сервер.

### 4.27. Плавна деградація (graceful degradation)

**Визначення.** Здатність системи продовжувати роботу з обмеженою функціональністю, коли одна з її частин недоступна.

**Простими словами.** Якщо відмова допоміжного сервісу кладе весь застосунок, то надійність цілого дорівнює надійності найслабшої ланки.

**Із практики.** Netflix проектує сервіси так, що при недоступності персональних рекомендацій користувач бачить загальний список популярного, а не помилку. Під час викладок це особливо важливо: сервіси оновлюються не одночасно.

**Де в демо.** Якщо ai-service недоступний, backend зберігає інцидент із категорією `UNCLASSIFIED`. Це зручно показати під час розгортання: зупинити ai-service і створити інцидент.

## 5. Зв'язок із практичним проектом № 4

| Рівень проекту | Вимога | Зразок із заняття | Що студент робить сам |
|---|---|---|---|
| 60 балів | CI в GitHub Actions на pull request | Блок 3, `.github/workflows/ci.yaml` | Власний застосунок, власні тести, workflow під свою мову |
| 75–89 | Gitea і Jenkins у контейнерах, webhook на pull request, Jenkinsfile з CI | Блок 4 і крок 5.1 | Розгортання платформи, налаштування hook, докази спрацювання |
| 90+ | CT зі збереженням моделі на хості, CD з перевіркою prediction | Кроки 5.2 і 5.3, блок 6 | Власна модель і дані, каталог на хості з підкаталогом на збірку |
| 96+ | Поріг якості | Крок 5.2 і другий сценарій блоку 6 | Власна метрика і поріг, демонстрація обох випадків |

Чого чекати на захисті:

- Hook має спрацьовувати сам. Просіть показати історію доставок webhook у Gitea і збірку, яку запустила подія pull request, а не кнопка.
- Модель має лежати на хості, а не в контейнері. Просіть виконати `ls` на хості.
- Для порогу якості просіть показати обидва випадки: модель пройшла і модель не пройшла, з тим, що застосунок лишився на попередній версії.
- Студенти не зобов'язані повторювати наш стек. Конфігурація Jenkins як код (CasC) це хороша практика, але у вказівках до проекту описано й ручне налаштування через вебінтерфейс; обидва варіанти прийнятні.

Демо навмисно простіше за production в кількох місцях (розділ «Чим production відрізняється» на сторінці лекції). Якщо студент на 96+ пропонує реєстр образів, порівняння з поточною моделлю замість фіксованого порогу або відкат одним кроком pipeline, це варто заохотити.

## 6. Усунення несправностей

| Симптом | Причина | Що зробити |
|---|---|---|
| `docker build` щоразу завантажує залежності Maven | Не працює кеш BuildKit | `docker buildx version` має працювати; у Dockerfile має бути `--mount=type=cache,target=/root/.m2` |
| ai-service у контейнері не стає healthy | Каталог моделі порожній або недоступний для читання | `docker compose logs ai-service`; перевірити `MODEL_DIR` і права на каталог |
| Перший запуск `train` триває кілька хвилин | Завантажуються модель ембеддингів і рідні бібліотеки | Прогріти том `triage-cache` до заняття |
| `permission denied ... /var/run/docker.sock` у Jenkins | Група сокета не збігається з `DOCKER_GID` | `stat -c %g /var/run/docker.sock`, виправити `platform/.env`, `docker compose up -d jenkins` |
| Pull request у Gitea не запускає збірку | Webhook не створено або доставка відхилена | Gitea: Settings → Webhooks → Recent Deliveries; у Jenkins: Scan Multibranch Pipeline Now |
| У доставці webhook помилка про недозволений хост | `ALLOWED_HOST_LIST` не містить Jenkins | Перевірити змінну в `platform/compose.yaml`, перезапустити Gitea |
| `git push gitea` питає пароль щоразу | Не ввімкнено кеш облікових даних | `git config credential.helper 'cache --timeout=7200'` |
| Етап CT не знаходить каталог моделі | Шлях усередині Jenkins не збігається з хостом | `/opt/mlops/models` підключено в Jenkins за тим самим шляхом |
| Quality gate падає на добрих даних | Змінено дані або поріг | `cat /opt/mlops/models/<TAG>/metrics.json`: поле `perCategoryAccuracy` покаже категорію |
| Smoke test: версія моделі не збігається | Застосунок підхопив старий каталог | Перевірити `TAG` і `MODEL_DIR` у консолі етапу CD |
| ai-service падає на старті з помилкою читання ONNX-моделі | Завантаження моделі обірвалося, у кеші лишився неповний файл | Локально видалити `~/.cache/incident-triage/onnx`; у контейнерах `docker volume rm triage-cache` і повторити навчання |
| Порт уже зайнятий | Лишилися процеси кроку 0.1 або попередній запуск | Зупинити процеси; `docker compose down` |

Загальне правило для заняття: якщо несправність не усунуто за дві хвилини, покажіть знімок екрана з репетиції, поясніть, що мало статися, і рухайтеся далі. Розбір причини перед аудиторією корисний лише тоді, коли він короткий.

## 7. Джерела

Звірено під час підготовки заміток:

- DORA, «DORA's software delivery performance metrics»: https://dora.dev/guides/dora-metrics/
- Google Cloud, «MLOps: Continuous delivery and automation pipelines in machine learning»: https://docs.cloud.google.com/architecture/mlops-continuous-delivery-and-automation-pipelines-in-machine-learning
- U.S. SEC, пресреліз 2013-222 про Knight Capital: https://www.sec.gov/news/press-release/2013-222
- CrowdStrike, «Channel File 291 Incident: Root Cause Analysis is Available»: https://www.crowdstrike.com/en-us/blog/channel-file-291-rca-available/
- Cloudflare, «Details of the Cloudflare outage on July 2, 2019»: https://blog.cloudflare.com/details-of-the-cloudflare-outage-on-july-2-2019
- CISA, попередження про tj-actions/changed-files (CVE-2025-30066): https://www.cisa.gov/news-events/alerts/2025/03/18/supply-chain-compromise-third-party-github-action-cve-2025-30066
- Jenkins, плагін Gitea: https://plugins.jenkins.io/gitea
- Spring AI, «Transformers (ONNX) Embeddings»: https://docs.spring.io/spring-ai/reference/2.0/api/embeddings/onnx.html

Класичні праці, на які спираються визначення (подано з пам'яті, без звірки сторінок):

- Martin Fowler, «Continuous Integration».
- Jez Humble, David Farley, «Continuous Delivery» (2010).
- Nicole Forsgren, Jez Humble, Gene Kim, «Accelerate» (2018).
- D. Sculley та ін., «Hidden Technical Debt in Machine Learning Systems» (2015).
- «The Twelve-Factor App».

Приклади без позначки ✔ у розділі 4 (Google, Amazon, Etsy, Netflix, Uber, CircleCI, left-pad, Log4Shell, GitLab, TeamTNT, Facebook, Zillow, Codecov, SolarWinds) наведено за загальновідомими публічними розповідями; цифри в них під час підготовки цих заміток із першоджерелами не звірялися.
