"""Fills a LOCAL LIFELAB with fictional Tunisian users and their content, through the real HTTP API
(so every validation rule applies exactly as it does for a real person).

    python seed.py --users 150           create the demo community
    python seed.py --purge               remove everything this script created

Every demo account has an address ending in @seed.invalid (a domain that can never receive mail) and the same documented
password, so they are easy to recognise, easy to remove and useless to an attacker. The script refuses to talk to
anything but localhost and never runs against a production stack.
"""
import argparse, concurrent.futures as cf, datetime as dt, json, random, re, subprocess, sys, threading, unicodedata, zlib
from collections import Counter, defaultdict
from pathlib import Path
from urllib.parse import urlparse

import requests

import content_articles, content_library, content_life, content_people, images

DOMAIN = "seed.invalid"
PASSWORD = "Demo-Password-1"
HERE = Path(__file__).parent
LOCK = threading.Lock()
FAILURES: Counter = Counter()
SAMPLES: dict = {}
CALLS = Counter()


def plain(s: str) -> str:
    return re.sub(r"[^a-z0-9]", "", unicodedata.normalize("NFKD", s.lower()).encode("ascii", "ignore").decode())


class Client:
    """One signed-in person: their own cookie jar and CSRF token."""

    def __init__(self, base: str):
        self.base = base
        self.s = requests.Session()
        self.s.get(f"{base}/api/v1/auth/csrf", timeout=30)

    def call(self, method: str, path: str, **kw):
        if method not in ("GET", "HEAD") and not self.s.cookies.get("XSRF-TOKEN"):
            self.s.get(f"{self.base}/api/v1/auth/csrf", timeout=30)  # the server drops the token after some writes
        headers = {"X-XSRF-TOKEN": self.s.cookies.get("XSRF-TOKEN") or ""}
        r = self.s.request(method, f"{self.base}{path}", headers=headers, timeout=60, **kw)
        key = f"{method} {re.sub(r'[0-9a-f]{8}-[0-9a-f-]{27}', '{id}', path)}"
        with LOCK:
            CALLS[key] += 1
            if r.status_code >= 400:
                FAILURES[(key, r.status_code)] += 1
                SAMPLES.setdefault((key, r.status_code), r.text[:200])
        return r

    def ok(self, method, path, **kw):
        r = self.call(method, path, **kw)
        return r.json() if r.status_code < 300 and r.content else None

    def upload(self, data: bytes, purpose: str):
        j = self.ok("POST", "/api/v1/files", files={"file": ("image.jpg", data, "image/jpeg")}, data={"purpose": purpose})
        return j["id"] if j else None


class Person:
    def __init__(self, idx: int, rng: random.Random):
        self.idx = idx
        self.rng = rng
        female = rng.random() < 0.5
        self.first = rng.choice(content_people.FIRST_F if female else content_people.FIRST_M)
        self.last = rng.choice(content_people.LAST)
        self.name = f"{self.first} {self.last}"
        self.email = f"{plain(self.first)}.{plain(self.last)}{idx}@{DOMAIN}"
        self.lang = rng.choices(["fr", "ar", "en"], [55, 25, 20])[0]
        self.city = rng.choice(content_people.CITIES)
        roles = ["writer", "reader", "maker", "explorer", "grower", "thinker"]
        weights = [55, 60, 25, 35, 50, 40]
        self.roles = {r for r in roles if rng.random() < weights[roles.index(r)] / 100}
        if not self.roles:
            self.roles = {rng.choice(roles)}
        self.public = rng.random() < 0.88
        self.client: Client | None = None
        self.id: str | None = None
        self.articles: list = []
        self.published: list = []   # ids of published articles
        self.experiences: list = []  # ids of public experiences
        self.books: list = []

    def today(self) -> dt.date:
        return dt.date.today()

    def ago(self, lo: int, hi: int) -> dt.date:
        return self.today() - dt.timedelta(days=self.rng.randint(lo, hi))


def psql(sql: str, container: str, user: str, db: str) -> str:
    out = subprocess.run(["docker", "exec", "-i", container, "psql", "-U", user, "-d", db, "-v", "ON_ERROR_STOP=1", "-tA"],
                         input=sql.encode(), capture_output=True)
    if out.returncode:
        raise RuntimeError(out.stderr.decode(errors="replace")[:600])
    return out.stdout.decode(errors="replace").strip()


def say(msg: str):
    print(msg, flush=True)


# ------------------------------------------------------------------ content builders
# the platform's own fixed article categories (see the post_categories table)
SLUGS = {"Fintech": "fintech", "Psychologie": "mental-health", "Tech & Startups": "technology",
         "Culture & Patrimoine": "creativity", "Voyage": "travel", "Cuisine": "lifestyle", "Éducation": "personal-development",
         "Santé & bien-être": "mental-health", "Sport": "lifestyle", "Environnement": "lifestyle",
         "Livres & littérature": "books-literature"}
_POOL = None


def article_pool():
    global _POOL
    if _POOL is not None:
        return _POOL
    pool = []
    for lang, cat, title, sub, body, tags in content_articles.ARTICLES:
        pool.append({"lang": lang, "category": cat, "title": title, "subtitle": sub, "body": body, "tags": tags})
    wiki = HERE / "data" / "wikipedia.json"
    labels = {"fr": ("Extrait de Wikipédia", "Source : Wikipédia (FR), article « {t} » — {u} — texte sous licence CC BY-SA 4.0, partagé ici avec attribution."),
              "en": ("Excerpt from Wikipedia", "Source: Wikipedia (EN), article “{t}” — {u} — text under the CC BY-SA 4.0 licence, shared here with attribution."),
              "ar": ("مقتطف من ويكيبيديا", "المصدر: ويكيبيديا (العربية)، مقال «{t}» — {u} — النص مرخّص بموجب CC BY-SA 4.0 ومنشور هنا مع الإشارة إلى المصدر.")}
    if wiki.exists():
        for a in json.loads(wiki.read_text(encoding="utf-8")):
            sub, src = labels[a["lang"]]
            tag_cat = re.sub(r"\s+", " ", re.sub(r"[^\w\- ]", "", a["category"])).strip().lower()[:30]
            pool.append({"lang": a["lang"], "category": a["category"], "title": a["title"][:200],
                         "subtitle": f"{sub} · {a['category']}"[:300],
                         "body": f"{a['body']}\n\n---\n\n*{src.format(t=a['title'], u=a['url'])}*",
                         "tags": [tag_cat, "wikipedia"], "wiki": True})
    _POOL = pool
    return pool


def assign_articles(people, rng):
    writers = [p for p in people if "writer" in p.roles]
    pool = list(article_pool())
    rng.shuffle(pool)
    by_lang = defaultdict(list)
    for a in pool:
        by_lang[a["lang"]].append(a)
    originals = [a for a in pool if not a.get("wiki")]
    # original pieces first, to writers of the same language, then the encyclopedia extracts spread out
    for a in originals:
        cands = [w for w in writers if w.lang == a["lang"]] or writers
        rng.choice(cands).articles.append(a)
    used = {id(a) for a in originals}
    rest = [a for a in pool if id(a) not in used]
    order = writers * 4
    rng.shuffle(order)
    i = 0
    for a in rest:
        cands = [w for w in order[i:i + 12] if w.lang == a["lang"]] or [order[i % len(order)]]
        cands[0].articles.append(a)
        i += 1
    return sum(len(w.articles) for w in writers)


def seed_person(p: Person, base: str, all_books):
    rng, c = p.rng, p.client
    # profile (left untouched for an existing real account: name, bio, avatar and visibility are theirs)
    if not getattr(p, "keep_profile", False):
        c.ok("PUT", "/api/v1/users/me", json={"displayName": p.name, "bio": content_people.bio(rng, p.lang, p.city)})
        initials = (p.first[0] + p.last.split()[-1][0]).upper()
        if rng.random() < 0.8:
            c.call("PUT", "/api/v1/users/me/avatar", files={"file": ("a.jpg", images.avatar(p.idx, initials), "image/jpeg")})
        c.ok("PUT", "/api/v1/users/me/visibility", json={"publicProfile": p.public})

    # WRITE
    for art in p.articles:
        cover = c.upload(images.pattern(rng.randint(0, 10**6)), "POST_COVER") if rng.random() < 0.75 else None
        publish = rng.random() < 0.88
        post = c.ok("POST", "/api/v1/posts", json={
            "kind": "ARTICLE", "title": art["title"], "subtitle": art["subtitle"], "content": art["body"],
            "category": SLUGS[art["category"]], "tags": art["tags"][:5], "coverFileId": cover,
            "status": "PRIVATE" if publish else "DRAFT"})
        if post and publish and c.ok("POST", f"/api/v1/posts/{post['id']}/publish"):
            p.published.append(post["id"])

    # READ
    if "reader" in p.roles:
        n = getattr(p, "book_count", None) or rng.randint(4, 11)
        chosen = rng.sample(all_books, min(n, len(all_books)))
        created = []
        for title, author, cat, pages in chosen:
            status = rng.choices(["COMPLETED", "READING", "PLANNED"], [55, 20, 25])[0]
            body = {"title": title, "author": author, "category": cat, "totalPages": pages, "status": status}
            if status != "PLANNED":
                start = p.ago(20, 330)
                body["startedOn"] = start.isoformat()
            if status == "COMPLETED":
                done = min(start + dt.timedelta(days=rng.randint(6, 60)), p.today() - dt.timedelta(days=1))
                body["finishedOn"] = max(done, start).isoformat()
                body["rating"] = rng.choices([5, 4, 3, 2], [35, 40, 20, 5])[0]
                if rng.random() < 0.55:
                    body["review"] = rng.choice(content_library.REVIEWS[p.lang][body["rating"]])
            if rng.random() < 0.7:
                body["coverFileId"] = c.upload(images.book_cover(zlib.crc32(title.encode()) % 10**6, title, author), "BOOK_COVER")
            b = c.ok("POST", "/api/v1/books", json=body)
            if not b:
                continue
            created.append(b["id"])
            if status == "READING":
                c.ok("PUT", f"/api/v1/books/{b['id']}/progress", json={"currentPage": rng.randint(5, max(6, int(pages * 0.8)))})
            if status != "PLANNED" and rng.random() < 0.4:
                c.ok("POST", f"/api/v1/books/{b['id']}/notes", json={
                    "type": "NOTE", "content": rng.choice(content_library.NOTES[p.lang]), "page": rng.randint(1, max(1, pages // 2))})
        if created and rng.random() < 0.5:
            name, desc = rng.choice(content_library.LISTS)
            lst = c.ok("POST", "/api/v1/reading-lists", json={"name": name, "description": desc})
            if lst:
                for bid in created[: rng.randint(1, min(6, len(created)))]:
                    c.ok("POST", f"/api/v1/reading-lists/{lst['id']}/books", json={"bookId": bid})
        if rng.random() < 0.35:
            wiki = [a for a in article_pool() if a.get("wiki")]
            if wiki:
                w = rng.choice(wiki)
                url = re.search(r"https?://\S+?(?=\s—)", w["body"])
                if url:
                    c.ok("POST", "/api/v1/reading-links", json={"url": url.group(0), "title": w["title"][:200],
                                                                 "note": "À lire plus tard."})

    # EXPLORE
    if "explorer" in p.roles:
        for title, kind, cat, loc, lat, lon, desc, tips in rng.sample(content_life.PLACES, rng.randint(2, 6)):
            status = rng.choices(["DONE", "WISHLIST", "PLANNED"], [60, 25, 15])[0]
            visibility = "PUBLIC" if (p.public and status == "DONE" and rng.random() < 0.8) else "PRIVATE"
            body = {"title": title, "kind": kind, "status": status, "description": desc, "tips": tips, "location": loc,
                    "category": cat, "latitude": lat, "longitude": lon, "favorite": rng.random() < 0.2,
                    "visibility": visibility}
            if status == "DONE":
                start = p.ago(10, 500)
                body.update(startDate=start.isoformat(), rating=rng.choices([5, 4, 3], [45, 40, 15])[0])
            elif status == "PLANNED":
                body["startDate"] = (p.today() + dt.timedelta(days=rng.randint(10, 120))).isoformat()
            e = c.ok("POST", "/api/v1/experiences", json=body)
            if not e:
                continue
            if status == "DONE":
                for k in range(rng.randint(1, 3)):
                    fid = c.upload(images.pattern(rng.randint(0, 10**6)), "EXPERIENCE_IMAGE")
                    if fid:
                        c.ok("POST", f"/api/v1/experiences/{e['id']}/images", json={"fileId": fid, "cover": k == 0})
            if visibility == "PUBLIC":
                p.experiences.append(e["id"])

    # CREATE
    if "maker" in p.roles:
        for title, cat, desc, steps, mats in rng.sample(content_life.PROJECTS, rng.randint(1, 3)):
            status = rng.choices(["COMPLETED", "IN_PROGRESS", "PLANNED", "PAUSED"], [30, 40, 20, 10])[0]
            done_steps = {"COMPLETED": len(steps), "IN_PROGRESS": rng.randint(1, max(1, len(steps) - 1)),
                          "PLANNED": 0, "PAUSED": rng.randint(0, len(steps) - 1)}[status]
            start = p.ago(15, 300)
            body = {"title": title, "description": desc, "category": cat, "status": status,
                    "difficulty": rng.choice(["BEGINNER", "INTERMEDIATE", "ADVANCED"]),
                    "progressPercent": 100 if status == "COMPLETED" else int(100 * done_steps / len(steps)),
                    "estimatedBudget": rng.choice([40, 80, 150, 300, 500]), "budgetCurrency": "TND",
                    "coverFileId": c.upload(images.pattern(rng.randint(0, 10**6)), "PROJECT_COVER")}
            if status != "PLANNED":
                body["startDate"] = start.isoformat()
            if status == "COMPLETED":
                body["completedOn"] = min(start + dt.timedelta(days=rng.randint(10, 90)), p.today()).isoformat()
            pr = c.ok("POST", "/api/v1/projects", json=body)
            if not pr:
                continue
            for i, s in enumerate(steps):
                c.ok("POST", f"/api/v1/projects/{pr['id']}/steps", json={"title": s, "done": i < done_steps})
            for kind, name, qty in mats:
                c.ok("POST", f"/api/v1/projects/{pr['id']}/materials", json={
                    "kind": kind, "name": name, "quantity": qty, "acquired": rng.random() < 0.6})

    # GROW
    if "grower" in p.roles:
        for title, cat, desc in rng.sample(content_life.GOALS, rng.randint(1, 3)):
            g = c.ok("POST", "/api/v1/goals", json={
                "title": title, "description": desc, "category": cat, "progressPercent": rng.choice([0, 10, 25, 40, 60, 80]),
                "targetDate": (p.today() + dt.timedelta(days=rng.randint(30, 300))).isoformat()})
            if g:
                for i, m in enumerate(rng.sample(content_life.MILESTONES, rng.randint(2, 4))):
                    c.ok("POST", f"/api/v1/goals/{g['id']}/milestones", json={"title": m, "done": i == 0 and rng.random() < 0.6})
        for name, per in rng.sample(content_life.HABITS, rng.randint(2, 5)):
            h = c.ok("POST", "/api/v1/habits", json={"name": name, "targetPerWeek": per})
            if h:
                for back in range(0, 40):
                    if rng.random() < per / 7 * 0.9:
                        day = (p.today() - dt.timedelta(days=back)).isoformat()
                        c.call("POST", f"/api/v1/habits/{h['id']}/logs", json={"date": day})
        for back in rng.sample(range(0, 40), rng.randint(3, 9)):
            kind, title, text = rng.choice(content_life.JOURNAL[p.lang])
            c.ok("POST", "/api/v1/journal", json={"kind": kind, "title": title, "content": text,
                                                    "entryDate": (p.today() - dt.timedelta(days=back)).isoformat()})
        for back in rng.sample(range(0, 25), rng.randint(5, 14)):
            c.ok("PUT", f"/api/v1/mood/{(p.today() - dt.timedelta(days=back)).isoformat()}", json={
                "mood": rng.choices([1, 2, 3, 4, 5], [4, 10, 28, 38, 20])[0], "energy": rng.randint(1, 5)})
        for t in rng.sample(["Terminer le rapport", "Marcher 3 fois", "Appeler la famille", "Préparer l'examen", "Ranger le bureau"], 3):
            c.ok("POST", "/api/v1/objectives", json={"title": t, "done": rng.random() < 0.4})

    # INSPIRE
    if "thinker" in p.roles:
        for title, area, note in rng.sample(content_life.IDEAS, rng.randint(2, 6)):
            c.ok("POST", "/api/v1/ideas", json={"title": title, "note": note, "area": area,
                                                 "status": rng.choice(["NEW", "EXPLORING", "NEW", "DONE", "SHELVED"]),
                                                 "pinned": rng.random() < 0.15})
        if rng.random() < 0.6:
            days_in = rng.randint(1, 6)
            ch = c.ok("POST", "/api/v1/challenges", json={
                "catalogKey": rng.choice(["write-7", "make-7", "wander-7", "curious-7", "kind-7"]),
                "startDate": (p.today() - dt.timedelta(days=days_in - 1)).isoformat()})
            if ch:
                for n in range(1, days_in + 1):
                    if rng.random() < 0.85:
                        c.call("PUT", f"/api/v1/challenges/{ch['id']}/days/{n}", json={"note": rng.choice(["Fait !", "Un peu difficile aujourd'hui.", "Très bien passé."])})

    # JOURNEY
    for title in rng.sample(content_life.MOMENTS, rng.randint(1, 3)):
        c.ok("POST", "/api/v1/journey/moments", json={"title": title, "date": p.ago(30, 1200).isoformat()})


def weighted_pick(rng, items, weights, k, exclude=None):
    out, seen = [], {exclude} if exclude else set()
    tries = 0
    while len(out) < k and tries < k * 10:
        tries += 1
        it = rng.choices(items, weights)[0]
        if it not in seen:
            seen.add(it)
            out.append(it)
    return out


def social(people, rng):
    public = [p for p in people if p.public]
    # a few people are far more followed than others
    pop = {p.id: (1 + len(p.published) * 3 + (6 if rng.random() < 0.08 else 0)) for p in public}
    targets = [p.id for p in public]
    weights = [pop[t] for t in targets]

    def follow(p):
        for t in weighted_pick(rng, targets, weights, rng.randint(2, min(45, len(targets) - 1)), exclude=p.id):
            p.client.call("POST", "/api/v1/follows", json={"userId": t})

    articles = [(a, p.id) for p in people for a in p.published]
    exps = [(e, p.id) for p in people for e in p.experiences]
    items = [("ARTICLE", a, o) for a, o in articles] + [("EXPERIENCE", e, o) for e, o in exps]
    iw = [1 + (rng.random() ** 3) * 30 for _ in items]  # a few go viral, most get a handful

    def engage(p):
        for typ, tid, owner in weighted_pick(rng, items, iw, rng.randint(3, 40)):
            if owner == p.id:
                continue
            p.client.call("POST", "/api/v1/likes", json={"targetType": typ, "targetId": tid})
            if rng.random() < 0.12:
                p.client.call("POST", "/api/v1/comments", json={
                    "targetType": typ, "targetId": tid, "body": rng.choice(content_life.COMMENTS[p.lang])})
            if rng.random() < 0.08:
                p.client.call("POST", "/api/v1/bookmarks", json={"targetType": typ, "targetId": tid})

    with cf.ThreadPoolExecutor(4) as ex:
        list(ex.map(follow, people))
        list(ex.map(engage, people))
    return len(articles), len(exps)


BACKDATE = """
-- the updated_at triggers would put every row back to "now": switch them off for this session only
set session_replication_role = replica;
update users set created_at = now() - (random() * 260 + 4) * interval '1 day' where email like '%@{d}';
update users set updated_at = created_at, last_login_at = now() - random() * interval '6 days' where email like '%@{d}';
update user_profiles p set created_at = u.created_at, updated_at = u.created_at from users u where u.id = p.user_id and u.email like '%@{d}';
with t as (select p.id, u.created_at uc, u.created_at + (now() - u.created_at) * (0.05 + 0.9 * random()) ts
           from posts p join users u on u.id = p.author_id where u.email like '%@{d}')
  update posts p set created_at = greatest(t.uc, t.ts - interval '3 hours'), updated_at = t.ts,
         published_at = case when p.status = 'PUBLISHED' then t.ts end from t where t.id = p.id;
{owned}
with t as (select f.id, greatest(a.created_at, b.created_at) base from follows f join users a on a.id = f.follower_id
           join users b on b.id = f.followee_id where a.email like '%@{d}')
  update follows f set created_at = t.base + (now() - t.base) * random(), updated_at = f.created_at from t where t.id = f.id;
{engage}
update notifications n set created_at = now() - random() * interval '30 days', read_at = case when random() < 0.7 then now() - random() * interval '20 days' end
  from users u where u.id = n.recipient_id and u.email like '%@{d}';
"""
OWNED = """with t as (select x.id, u.created_at uc, u.created_at + (now() - u.created_at) * (0.05 + 0.9 * random()) ts
           from {tbl} x join users u on u.id = x.{col} where u.email like '%@{d}')
  update {tbl} x set created_at = t.ts, updated_at = t.ts from t where t.id = x.id;
"""
ENGAGE = """with t as (select x.id, greatest(u.created_at, coalesce(p.published_at, e.created_at, u.created_at)) base
           from {tbl} x join users u on u.id = x.{col} left join posts p on p.id = x.target_id and x.target_type = 'ARTICLE'
           left join experiences e on e.id = x.target_id and x.target_type = 'EXPERIENCE' where u.email like '%@{d}')
  update {tbl} x set created_at = t.base + (now() - t.base) * random(), updated_at = x.created_at from t where t.id = x.id;
"""


def backdate(args):
    owned = "".join(OWNED.format(tbl=t, col=c, d=DOMAIN) for t, c in
                    [("experiences", "owner_id"), ("books", "owner_id"), ("projects", "owner_id"), ("ideas", "owner_id"),
                     ("life_moments", "owner_id")])
    engage = "".join(ENGAGE.format(tbl=t, col=c, d=DOMAIN) for t, c in
                     [("content_likes", "user_id"), ("comments", "author_id"), ("bookmarks", "user_id")])
    psql(BACKDATE.format(d=DOMAIN, owned=owned, engage=engage), args.db_container, args.db_user, args.db_name)


# ------------------------------------------------------------------ commands
def purge(args):
    n = psql(f"select count(*) from users where email like '%@{DOMAIN}'", args.db_container, args.db_user, args.db_name)
    psql(f"delete from users where email like '%@{DOMAIN}'", args.db_container, args.db_user, args.db_name)
    say(f"removed {n} demo accounts and everything they own (their uploaded image files stay on disk in the uploads folder)")
    if args.purge_e2e:
        m = psql("select count(*) from users where email like 'e2e-%@example.com'", args.db_container, args.db_user, args.db_name)
        psql("delete from users where email like 'e2e-%@example.com'", args.db_container, args.db_user, args.db_name)
        say(f"removed {m} leftover end-to-end test accounts")


def showcase(args):
    """One extra, fully populated account to browse the product with: every module filled, public profile, many followers."""
    host = urlparse(args.base).hostname
    if host not in ("localhost", "127.0.0.1"):
        sys.exit("refusing to seed anything but a local instance")
    rng = random.Random(args.seed + 99)
    p = Person(0, rng)
    p.first, p.last, p.name, p.email, p.lang = "Amira", "Ben Salah", "Amira Ben Salah", f"demo@{DOMAIN}", "fr"
    p.city, p.public = ("Tunis", "تونس"), True
    p.roles = {"writer", "reader", "maker", "explorer", "grower", "thinker"}
    p.articles = [{"lang": l, "category": c, "title": t, "subtitle": st, "body": b, "tags": tg}
                  for l, c, t, st, b, tg in content_articles.SHOWCASE]
    c = Client(args.base)
    c.call("POST", "/api/v1/auth/register", json={"email": p.email, "password": PASSWORD, "displayName": p.name})
    psql(f"update users set email_verified = true where email = '{p.email}'", args.db_container, args.db_user, args.db_name)
    r = c.call("POST", "/api/v1/auth/login", json={"email": p.email, "password": PASSWORD})
    p.client, p.id = c, r.json()["id"]
    seed_person(p, args.base, content_library.BOOKS)
    rows = psql(f"select email from users where email like '%@{DOMAIN}' and email <> '{p.email}' order by random() limit 60",
                args.db_container, args.db_user, args.db_name).split()
    for em in rows:
        o = Client(args.base)
        if o.call("POST", "/api/v1/auth/login", json={"email": em, "password": PASSWORD}).status_code != 200:
            continue
        o.call("POST", "/api/v1/follows", json={"userId": p.id})
        for a in p.published:
            if rng.random() < 0.5:
                o.call("POST", "/api/v1/likes", json={"targetType": "ARTICLE", "targetId": a})
            if rng.random() < 0.15:
                o.call("POST", "/api/v1/comments", json={"targetType": "ARTICLE", "targetId": a,
                                                          "body": rng.choice(content_life.COMMENTS["fr"])})
    backdate(args)
    say(f"showcase account ready: {p.email} / {PASSWORD}  ({len(p.published)} articles published)")


def adopt(args):
    """Fill an existing real local account with demo content, keeping its name, bio, avatar and privacy as they are.
    The account's password hash is swapped for the demo one for the duration of the run and put back, byte for byte,
    in a finally block; nothing about the owner's credentials remains changed."""
    host = urlparse(args.base).hostname
    if host not in ("localhost", "127.0.0.1"):
        sys.exit("refusing to seed anything but a local instance")
    em = args.adopt.lower()
    q = lambda sql: psql(sql, args.db_container, args.db_user, args.db_name)
    if "'" in em:
        sys.exit("invalid address")
    original = q(f"select password_hash from users where email = '{em}'")
    demo = q(f"select password_hash from users where email = 'demo@{DOMAIN}'")
    if not original or not demo:
        sys.exit("account or demo account not found (run --showcase first)")
    name = q(f"select display_name from user_profiles p join users u on u.id = p.user_id where u.email = '{em}'")
    rng = random.Random(args.seed + 7)
    p = Person(9000, rng)
    p.name, p.email, p.lang, p.city, p.public = name, em, "fr", ("Tunis", "تونس"), False
    p.first, p.last = name.split()[0], name.split()[-1]
    p.roles = {"writer", "reader", "maker", "explorer", "grower", "thinker"}
    p.keep_profile, p.book_count = True, 18
    p.articles = [{"lang": l, "category": c, "title": t, "subtitle": st, "body": b, "tags": tg}
                  for l, c, t, st, b, tg in content_articles.ADOPTED]
    try:
        q(f"update users set password_hash = '{demo}' where email = '{em}'")
        c = Client(args.base)
        r = c.call("POST", "/api/v1/auth/login", json={"email": em, "password": PASSWORD})
        if r.status_code != 200:
            sys.exit(f"could not sign in ({r.status_code})")
        p.client, p.id = c, r.json()["id"]
        seed_person(p, args.base, content_library.BOOKS)
    finally:
        q(f"update users set password_hash = '{original}' where email = '{em}'")
        back = q(f"select password_hash = '{original}' from users where email = '{em}'")
        say(f"original password hash restored: {back}")
    # a few readers react to the new articles (rows added directly, dated after publication)
    q(f"""set session_replication_role = replica;
    insert into content_likes (id, user_id, target_type, target_id, created_at, updated_at)
      select gen_random_uuid(), u.id, 'ARTICLE', po.id, t, t
      from posts po join users me on me.id = po.author_id and me.email = '{em}' and po.status = 'PUBLISHED',
           (select id from users where email like '%@{DOMAIN}' order by random() limit 40) u,
           lateral (select po.published_at + (now() - po.published_at) * random() t) x
      where random() < 0.6 on conflict do nothing;""")
    say(f"done for {em}")


def run(args):
    host = urlparse(args.base).hostname
    if host not in ("localhost", "127.0.0.1"):
        sys.exit("refusing to seed anything but a local instance")
    if psql(f"select count(*) from users where email like '%@{DOMAIN}'", args.db_container, args.db_user, args.db_name) != "0":
        sys.exit("demo accounts already exist: run  python seed.py --purge  first")
    rng = random.Random(args.seed)
    people = [Person(i + 1, rng) for i in range(args.users)]
    assigned = assign_articles(people, rng)
    say(f"{len(people)} people, {assigned} articles to place")

    def register(p):
        c = Client(args.base)
        r = c.call("POST", "/api/v1/auth/register", json={"email": p.email, "password": PASSWORD, "displayName": p.name})
        p.client = c
        return r.status_code
    with cf.ThreadPoolExecutor(4) as ex:
        codes = Counter(ex.map(register, people))
    say(f"registered: {dict(codes)}")
    psql(f"update users set email_verified = true where email like '%@{DOMAIN}'", args.db_container, args.db_user, args.db_name)

    def login(p):
        r = p.client.call("POST", "/api/v1/auth/login", json={"email": p.email, "password": PASSWORD})
        if r.status_code == 200:
            p.id = r.json()["id"]
        return r.status_code
    with cf.ThreadPoolExecutor(4) as ex:
        say(f"logged in: {dict(Counter(ex.map(login, people)))}")
    people = [p for p in people if p.id]

    done = 0
    def work(p):
        nonlocal done
        try:
            seed_person(p, args.base, content_library.BOOKS)
        except Exception as e:  # one person's failure must not stop the others
            say(f"  ! {p.email}: {type(e).__name__}: {e}")
        done += 1
        if done % 10 == 0:
            say(f"  content for {done}/{len(people)} people")
    with cf.ThreadPoolExecutor(4) as ex:
        list(ex.map(work, people))
    arts, exps = social(people, rng)
    say(f"social graph built over {arts} published articles and {exps} public experiences")
    backdate(args)
    say("dates spread over the last months")
    try:
        requests.delete(f"{args.mailpit}/api/v1/search", params={"query": f"to:{DOMAIN}"}, timeout=20)
    except requests.RequestException:
        pass
    say("\nAPI calls: " + str(sum(CALLS.values())))
    if FAILURES:
        say("refused calls (expected for a few, e.g. a like on your own content or a repeated tick):")
        for (key, code), n in FAILURES.most_common(14):
            say(f"  {n:5d}  {code}  {key}   e.g. {SAMPLES[(key, code)][:110]}")


if __name__ == "__main__":
    sys.stdout.reconfigure(encoding="utf-8")
    ap = argparse.ArgumentParser()
    ap.add_argument("--base", default="http://localhost:3000")
    ap.add_argument("--users", type=int, default=150)
    ap.add_argument("--seed", type=int, default=2026)
    ap.add_argument("--purge", action="store_true")
    ap.add_argument("--adopt", metavar="EMAIL", help="fill an existing local account with demo content (keeps its profile)")
    ap.add_argument("--showcase", action="store_true", help="add one fully populated demo account (demo@seed.invalid)")
    ap.add_argument("--backdate-only", action="store_true", help="redo only the spreading of dates")
    ap.add_argument("--purge-e2e", action="store_true", help="also remove the e2e-*@example.com test accounts")
    ap.add_argument("--mailpit", default="http://localhost:8025")
    ap.add_argument("--db-container", default="lifelab-db-1")
    ap.add_argument("--db-user", default="lifelab")
    ap.add_argument("--db-name", default="lifelab")
    a = ap.parse_args()
    purge(a) if a.purge else (backdate(a) if a.backdate_only else (showcase(a) if a.showcase else (adopt(a) if a.adopt else run(a))))
