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
