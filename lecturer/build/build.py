#!/usr/bin/env python3
# -*- coding: utf-8 -*-
"""Builds lecture.html and LECTURER_NOTES.md from content.py, notes_*.md and the verified solution files.
Usage: python3 build.py   (run from anywhere; paths are relative to this file)"""
import json
import pathlib
import re
import sys

HERE = pathlib.Path(__file__).resolve().parent
LECTURER = HERE.parent
SOLUTION = LECTURER / "solution"
sys.path.insert(0, str(HERE))
import content  # noqa: E402
import notes_blocks  # noqa: E402


def sol(path):
    return (SOLUTION / path).read_text(encoding="utf-8").rstrip("\n")


def f(path, note=""):
    return {"path": path, "note": note, "text": sol(path)}


def stage_span(lines, name):
    """Line span [start, end) of the Jenkinsfile block stage('name') { ... }."""
    start = next(i for i, l in enumerate(lines) if re.search(r"stage\('%s'\)" % re.escape(name), l))
    depth, seen = 0, False
    for i in range(start, len(lines)):
        # braces inside sh ''' ... ''' are balanced in our file, so plain counting is enough
        depth += lines[i].count("{") - lines[i].count("}")
        seen = seen or "{" in lines[i]
        if seen and depth == 0:
            return start, i + 1
    raise ValueError(name)


def jenkins_stage(name):
    lines = sol("Jenkinsfile").split("\n")
    a, b = stage_span(lines, name)
    return "\n".join(lines[a:b])


def jenkins_without(names):
    lines = sol("Jenkinsfile").split("\n")
    for n in names:
        a, b = stage_span(lines, n)
        del lines[a:b]
    return "\n".join(lines)


def images_to_pull():
    imgs = re.findall(r"^\s*image:\s*(\S+)", sol("platform/compose.yaml"), re.M)
    imgs = [i for i in imgs if not i.startswith("platform/")]
    imgs += re.findall(r"^FROM\s+(\S+)", sol("platform/jenkins/Dockerfile"), re.M)
    imgs += sorted(set(re.findall(r"--from=(\S+:\S+)", sol("platform/jenkins/Dockerfile"))))
    return imgs


LATER = ["CT", "Quality gate", "CD", "Smoke test"]
CORRUPT = "sed -i 's/^DATABASE,/NETWORK,/' ai-service/data/train.csv"

STEPS = {
    "intro": [
        {"n": "0.1", "title": "Запустити каркас без контейнерів", "stage": "ci",
         "why": "Показуємо відправну точку: застосунок працює, але кожна дія ручна. Щоб не чекати завантажень на парі, зберіть і навчіть заздалегідь, а на занятті лише запустіть.",
         "run": ["cd ai-service && ./mvnw -q package -DskipTests",
                 "java -jar target/ai-service.jar train        # model/vector-store.json, model/metrics.json",
                 "java -jar target/ai-service.jar &            # http://localhost:8082",
                 "cd ../backend && ./mvnw -q spring-boot:run &   # http://localhost:8081",
                 "cd ../frontend && npm install && npm run dev  # http://localhost:5173"],
         "expect": "На http://localhost:5173 створюємо інцидент «Replication lag on the orders database keeps growing» і бачимо категорію `DATABASE`. Позначка моделі в заголовку показує версію `local`.",
         "pit": "Після показу зупиніть усі три процеси: порти 8081 і 8082 далі потрібні контейнерам."},
    ],
    "containers": [
        {"n": "2.1", "title": "backend: Dockerfile з етапами `build`, `test`, `runtime`", "stage": "ci", "open": True,
         "why": "Один файл дає і перевірку, і артефакт. Ціль `test` стане етапом тестів у Jenkins, де немає ні JDK, ні Maven.",
         "files": [f("backend/Dockerfile"), f("backend/.dockerignore", "щоб у контекст збірки не потрапляло зайве")],
         "run": ["export TAG=dev",
                 "docker build --target test backend              # збірка і тести",
                 "docker build -t incident-triage/backend:$TAG backend   # фінальний образ, шари з кешу",
                 "docker image ls incident-triage/backend"],
         "expect": "Перша команда показує `Tests run: ..., Failures: 0` і `BUILD SUCCESS`. Друга завершується за секунди, бо етап `build` уже в кеші.",
         "pit": "Якщо кожна збірка заново завантажує залежності Maven, не працює кеш BuildKit: перевірте `docker buildx version` і рядок `--mount=type=cache` у Dockerfile."},
        {"n": "2.2", "title": "ai-service: той самий образ і служить, і навчає", "stage": "ct",
         "why": "Образ містить дані та режим `train`. Модель пишемо у каталог на хості, кеш завантажень тримаємо в томі `triage-cache`.",
         "files": [f("ai-service/Dockerfile"), f("ai-service/.dockerignore")],
         "run": ["docker build --target test ai-service",
                 "docker build -t incident-triage/ai-service:$TAG ai-service",
                 "export MODEL_DIR=/opt/mlops/models/$TAG",
                 "# каталог створює демон Docker від root, передаємо його користувачу app",
                 "docker run --rm --user 0 --entrypoint install -v \"$MODEL_DIR:/model\" \\",
                 "    incident-triage/ai-service:$TAG -d -o app -g app /model",
                 "docker run --rm -v \"$MODEL_DIR:/model\" -v triage-cache:/cache \\",
                 "    -e TRIAGE_MODEL_VERSION=$TAG incident-triage/ai-service:$TAG train",
                 "cat $MODEL_DIR/metrics.json"],
         "expect": "У `/opt/mlops/models/dev` на хості з'явилися `vector-store.json` і `metrics.json` з `\"accuracy\" : 1.0`, `trainSize` 150, `testSize` 50.",
         "pit": "Перший запуск завантажує модель ембеддингів і бібліотеки (сотні мегабайтів). Зробіть його до заняття: том `triage-cache` збереже завантажене."},
        {"n": "2.3", "title": "frontend: збірка на Node, роздача через nginx", "stage": "ci",
         "why": "У фінальному образі немає Node і вихідного коду, лише статичні файли. Тут видно класичний порядок шарів: спершу залежності, потім код. nginx також проксує `/api` на backend, тому браузеру потрібна одна адреса.",
         "files": [f("frontend/Dockerfile"), f("frontend/nginx.conf"), f("frontend/.dockerignore")],
         "run": ["docker build -t incident-triage/frontend:$TAG frontend"],
         "expect": "Збірка проходить `npm ci`, перевірку типів і `vite build`; образ займає десятки мегабайтів."},
        {"n": "2.4", "title": "compose.yaml: три образи як один застосунок", "stage": "cd",
         "why": "Файл лише посилається на готові образи за тегом: розгортаємо рівно те, що зібрали й перевірили. Той самий файл потім виконає Jenkins.",
         "files": [f("compose.yaml")],
         "run": ["docker compose up -d --wait        # TAG і MODEL_DIR беруться з оточення",
                 "docker compose ps",
                 "curl -s localhost:8081/api/model"],
         "expect": "Усі три контейнери `healthy`. На http://localhost:8090 працює застосунок, позначка моделі показує `dev`.",
         "pit": "`MODEL_DIR` має бути абсолютним шляхом. Якщо ai-service не стає healthy, дивіться `docker compose logs ai-service`: найчастіше каталог моделі порожній."},
    ],
    "actions": [
        {"n": "3.1", "title": "Workflow: CI на кожен pull request", "stage": "ci", "open": True,
         "why": "Три job'и перевіряють сервіси паралельно, четверта збирає образи. Токен має лише право читання.",
         "files": [f(".github/workflows/ci.yaml")],
         "run": ["git checkout -b ci",
                 "git add . && git commit -m \"Containerize services and add CI workflow\"",
                 "git push -u origin ci",
                 "# на GitHub: Compare & pull request"],
         "expect": "У pull request з'являються перевірки workflow `CI`; за кілька хвилин усі зелені. У вкладці Actions видно паралельні job'и та артефакти зі звітами тестів."},
        {"n": "3.2", "title": "Червона перевірка: зламати тест навмисно", "stage": "gate",
         "why": "Pipeline, який ніколи не падав, нічого не довів. Показуємо, що помилка зупиняє злиття.",
         "run": ["sed -i 's/UNCLASSIFIED/UNKNOWN/' backend/src/main/java/com/example/triage/backend/model/Classification.java",
                 "git commit -am \"Break a test on purpose\" && git push",
                 "# дочекатися червоної перевірки, відкрити лог job'и test (backend)",
                 "git revert --no-edit HEAD && git push"],
         "expect": "Job `test (backend)` червона, у лозі видно назву тесту, що впав. Після `revert` перевірки знову зелені."},
        {"n": "3.3", "title": "Зробити перевірки обов'язковими і злити", "stage": "gate",
         "why": "Без правила гілки зелена галочка лише порада. З правилом кнопка Merge недоступна, доки CI не пройде.",
         "run": ["# GitHub: Settings → Rules → Rulesets → New branch ruleset для main",
                 "#   Require a pull request before merging",
                 "#   Require status checks to pass: вибрати job'и workflow CI",
                 "# потім Merge pull request",
                 "git checkout main && git pull"],
         "expect": "`main` містить Dockerfile, compose.yaml і workflow. Прямий `git push origin main` тепер відхиляється."},
    ],
    "break": [
        {"n": "☕", "title": "Завантажити образи платформи заздалегідь", "stage": "ci", "open": True,
         "why": "Щоб наступний блок почався з роботи, а не з очікування.",
         "run": ["docker pull %s" % i for i in images_to_pull()]},
    ],
    "platform": [
        {"n": "4.1", "title": "platform/compose.yaml: Gitea і Jenkins", "stage": "ci", "open": True,
         "why": "Уся платформа описана одним файлом. Зверніть увагу на три рядки Jenkins: сокет Docker, каталог моделей за тим самим шляхом і дозвіл Gitea надсилати webhook на `jenkins`.",
         "files": [f("platform/compose.yaml"), f("platform/.gitignore", "файл .env із токеном не має потрапити в git")],
         "run": ["cd platform", "docker compose up -d gitea"],
         "expect": "http://localhost:3000 відкриває Gitea без майстра встановлення."},
        {"n": "4.2", "title": "bootstrap.sh: користувач, токен, репозиторій", "stage": "ci",
         "why": "Те, що зазвичай клацають у вебінтерфейсі, записано скриптом: його можна повторити й перевірити. Скрипт безпечно запускати вдруге.",
         "files": [f("platform/bootstrap.sh")],
         "run": ["chmod +x bootstrap.sh && ./bootstrap.sh", "cat .env        # логін і пароль для Gitea та Jenkins"],
         "expect": "Скрипт друкує логін і пароль. У Gitea з'явився репозиторій `incident-triage` з нашим кодом у `main`.",
         "pit": "Скрипт надсилає в Gitea поточний коміт лише тоді, коли створює репозиторій; повторний запуск нічого не надсилає. Якщо зміни з попереднього блоку не злиті в `main`, їх там не буде."},
        {"n": "4.3", "title": "Jenkins як код: образ, плагіни, конфігурація", "stage": "ci",
         "why": "Плагіни ставляться під час збірки образу, налаштування і завдання описані в `casc.yaml`. У вебінтерфейсі ми нічого не налаштовуємо, лише дивимося.",
         "files": [f("platform/jenkins/Dockerfile"), f("platform/jenkins/plugins.txt"), f("platform/jenkins/casc.yaml")],
         "run": ["docker compose up -d --build jenkins", "docker compose logs -f jenkins     # до рядка «Jenkins is fully up and running»"],
         "expect": "На http://localhost:8080 після входу видно завдання `incident-triage`. У Gitea: репозиторій → Settings → Webhooks з'явився hook на `http://jenkins:8080/gitea-webhook/post`.",
         "pit": "Якщо webhook не з'явився, Jenkins стартував без токена: перевірте, що `bootstrap.sh` виконано до запуску Jenkins і `.env` не порожній."},
    ],
    "jenkinsfile": [
        {"n": "5.1", "title": "Jenkinsfile: каркас і етап CI, перший pull request у Gitea", "stage": "ci", "open": True,
         "why": "Починаємо з найменшого робочого pipeline і одразу перевіряємо головне: чи запускає його webhook.",
         "files": [{"path": "Jenkinsfile", "note": "крок 1: каркас і етап CI", "text": jenkins_without(LATER)}],
         "run": ["cd ..        # корінь репозиторію",
                 "git checkout -b pipeline",
                 "git add . && git commit -m \"Add platform and Jenkinsfile with CI stage\"",
                 "git config credential.helper 'cache --timeout=7200'   # логін і пароль з platform/.env спитають один раз",
                 "git push -u gitea pipeline",
                 "# Gitea: New Pull Request, pipeline → main"],
         "expect": "За кілька секунд у Jenkins з'являється збірка `PR-1 #1`. У Gitea в історії webhook видно доставку з кодом 200. Збірка проходить тести двох сервісів і збирає три образи з тегом `PR-1-1`.",
         "pit": "Збірка не стартувала: відкрийте в Gitea Settings → Webhooks → Recent Deliveries. Код не 200 покаже причину; найчастіша це обмеження `ALLOWED_HOST_LIST`."},
        {"n": "5.2", "title": "Етапи CT і Quality gate", "stage": "ct",
         "why": "Навчає той самий образ, що пройшов тести. Модель пишеться в каталог хоста з назвою збірки; поріг вирішує, чи йти далі.",
         "files": [{"path": "Jenkinsfile", "note": "додати після етапу CI", "text": jenkins_stage("CT") + "\n" + jenkins_stage("Quality gate")}],
         "run": ["git commit -am \"Add CT stage and quality gate\" && git push",
                 "# webhook запускає PR-1 #2; після збірки на хості:",
                 "ls -l /opt/mlops/models/PR-1-2",
                 "cat /opt/mlops/models/PR-1-2/metrics.json"],
         "expect": "У консолі Jenkins надруковано `metrics.json` з точністю 1.0, етап Quality gate зелений. На хості є каталог `/opt/mlops/models/PR-1-2` з двома файлами.",
         "pit": "Шлях у `-v` це шлях на хості. Якщо каталог шукати всередині контейнера Jenkins за іншим шляхом, його там не буде: тому в `platform/compose.yaml` каталог підключено за тим самим шляхом."},
        {"n": "5.3", "title": "Етапи CD і Smoke test", "stage": "cd",
         "why": "Розгортання це та сама команда compose, що й у блоці 2, тільки з тегом і каталогом моделі цієї збірки. Smoke test підтверджує, що працює саме ця версія.",
         "files": [{"path": "Jenkinsfile", "note": "додати після Quality gate", "text": jenkins_stage("CD") + "\n" + jenkins_stage("Smoke test")}],
         "run": ["git commit -am \"Add CD stage and smoke test\" && git push",
                 "# після збірки PR-1 #3:",
                 "docker compose ps",
                 "curl -s localhost:8081/api/model"],
         "expect": "Усі п'ять етапів зелені. На http://localhost:8090 позначка моделі показує `PR-1-3`. Після цього зливаємо pull request у Gitea.",
         "pit": "Якщо етап CD завис на очікуванні healthy, дивіться `docker compose logs ai-service`: зазвичай каталог моделі недоступний для читання."},
    ],
    "loop": [
        {"n": "6.1", "title": "Добрий pull request: більше навчальних даних", "stage": "cd", "open": True,
         "why": "Змінюємо лише дані. Код не чіпаємо, але pipeline перенавчає модель і розгортає її.",
         "run": ["git checkout main && git pull gitea main",
                 "git checkout -b more-data",
                 "tail -n +2 ../lecturer/props/extra-train.csv >> ai-service/data/train.csv",
                 "git commit -am \"Add 20 labelled incidents\" && git push -u gitea more-data",
                 "# Gitea: New Pull Request → чекаємо збірку PR-2 #1",
                 "curl -s localhost:8081/api/model"],
         "expect": "Збірка зелена. `modelVersion` дорівнює `PR-2-1`, `trainSize` зріс зі 150 до 170. В інтерфейсі нова версія моделі. Від `git push` до оновленого застосунку минуло кілька хвилин без жодної ручної дії."},
        {"n": "6.2", "title": "Поганий pull request: зіпсовані мітки", "stage": "gate",
         "why": "Імітуємо помилку в даних: усі приклади про бази даних позначено як мережеві. Тести коду цього не бачать.",
         "run": ["git checkout main && git checkout -b relabel",
                 CORRUPT,
                 "git commit -am \"Relabel database incidents\" && git push -u gitea relabel",
                 "# Gitea: New Pull Request → чекаємо збірку PR-3 #1",
                 "curl -s localhost:8081/api/model      # версія не змінилася"],
         "expect": "Етап CI зелений, CT зелений, Quality gate червоний: точність 0,78 при порозі 0,90. Етапи CD і Smoke test не виконувалися. Застосунок і далі працює на `PR-2-1`. Pull request закриваємо без злиття.",
         "pit": "Каталог `/opt/mlops/models/PR-3-1` з поганою моделлю лишився на диску навмисно: його `metrics.json` показує, які саме категорії постраждали."},
    ],
}


def md_code(text, lang=""):
    return "```%s\n%s\n```" % (lang, text)


LANG = {"Dockerfile": "dockerfile", "Jenkinsfile": "groovy", ".yaml": "yaml", ".yml": "yaml", ".sh": "bash", ".conf": "nginx", ".txt": "text"}


def lang_of(path):
    for k, v in LANG.items():
        if path.endswith(k):
            return v
    return "text"


def plain(t):
    return re.sub(r"\[(CI|CT|CD|GATE)\]\s*", "", t)


def notes_steps(block_id):
    out = []
    for s in STEPS.get(block_id, []):
        out.append("#### Крок %s. %s\n" % (s["n"], plain(s["title"])))
        if s.get("why"):
            out.append(plain(s["why"]) + "\n")
        for fl in s.get("files", []):
            note = " (%s)" % fl["note"] if fl.get("note") else ""
            out.append("Файл `%s`%s:\n\n%s\n" % (fl["path"], note, md_code(fl["text"], lang_of(fl["path"]))))
        if s.get("run"):
            out.append("Команди:\n\n%s\n" % md_code("\n".join(s["run"]), "bash"))
        if s.get("expect"):
            out.append("**Що має вийти.** " + plain(s["expect"]) + "\n")
        if s.get("pit"):
            out.append("**Типова помилка.** " + plain(s["pit"]) + "\n")
    return "\n".join(out)


def build_notes():
    parts = [(HERE / "notes_head.md").read_text(encoding="utf-8").rstrip()]
    parts.append("## 3. Сценарій заняття блок за блоком\n")
    for b in content.blocks(STEPS):
        nb = notes_blocks.BLOCKS.get(b["id"], {})
        parts.append("### Блок %s. %s (%d хв)\n" % (b["n"], b["title"], b["minutes"]))
        if b.get("goal"):
            parts.append("**Мета.** " + plain(b["goal"]) + "\n")
        if nb.get("say"):
            parts.append("**Що сказати.**\n\n" + "\n".join("- " + x for x in nb["say"]) + "\n")
        steps_md = notes_steps(b["id"])
        if steps_md:
            parts.append(steps_md)
        if nb.get("time"):
            parts.append("**Час.** " + nb["time"] + "\n")
        if nb.get("honest"):
            parts.append("**Що сказати чесно: де стенд відступає від production.**\n\n" + "\n".join("- " + x for x in nb["honest"]) + "\n")
        if nb.get("fallback"):
            parts.append("**Якщо щось пішло не так.**\n\n" + "\n".join("- " + x for x in nb["fallback"]) + "\n")
        for p in b.get("parts", []):
            for a in p.get("asks", []):
                parts.append("**Запитання до аудиторії.** %s\n\n*Очікувана відповідь.* %s\n" % (plain(a["q"]), plain(a["a"])))
    parts.append((HERE / "notes_definitions.md").read_text(encoding="utf-8").rstrip())
    parts.append((HERE / "notes_tail.md").read_text(encoding="utf-8").rstrip())
    return "\n\n".join(parts) + "\n"


def build_page():
    data = {"meta": content.META, "blocks": content.blocks(STEPS), "pipeline": content.PIPELINE, "quiz": content.QUIZ}
    js = json.dumps(data, ensure_ascii=False, separators=(",", ":")).replace("</", "<\\/")
    tpl = (HERE / "template.html").read_text(encoding="utf-8")
    assert "/*__DATA__*/" in tpl
    return tpl.replace("/*__DATA__*/", js)


def main():
    total = sum(b["minutes"] for b in content.blocks(STEPS))
    assert total == content.META["total"], "block minutes sum to %d" % total
    (LECTURER / "lecture.html").write_text(build_page(), encoding="utf-8")
    (LECTURER / "LECTURER_NOTES.md").write_text(build_notes(), encoding="utf-8")
    print("lecture.html %d bytes, LECTURER_NOTES.md %d bytes, %d minutes" % (
        (LECTURER / "lecture.html").stat().st_size, (LECTURER / "LECTURER_NOTES.md").stat().st_size, total))


if __name__ == "__main__":
    main()
