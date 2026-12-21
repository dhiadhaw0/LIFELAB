"""Downloads real encyclopedia articles (Wikipedia, CC BY-SA 4.0) into data/wikipedia.json.

Only the first ~4,500 characters of each article are kept, cut at a paragraph boundary, and every entry carries the
source title, URL and licence so the platform can show the attribution. Run once; the result is committed so seeding
works offline.   python fetch_wikipedia.py
"""
import json, re, sys, time
from pathlib import Path
import requests

HEADERS = {"User-Agent": "lifelab-demo-seeder/1.0 (open-licence content import)"}
MAX_CHARS = 4500

# category -> [(language, title)]
TOPICS = {
    "Fintech": [
        ("fr", "Technologie financière"), ("fr", "Paiement mobile"), ("fr", "Monnaie électronique"),
        ("fr", "Financement participatif"), ("fr", "Microfinance"), ("fr", "Chaîne de blocs"),
        ("fr", "Néobanque"), ("fr", "Open banking"), ("fr", "Cryptomonnaie"), ("fr", "Dinar tunisien"),
        ("fr", "Banque centrale de Tunisie"), ("fr", "Inclusion financière"), ("fr", "Carte de paiement"),
        ("en", "Financial technology"), ("en", "Mobile payments in Africa"), ("en", "Central bank digital currency"),
        ("en", "Robo-advisor"), ("en", "Peer-to-peer lending"), ("ar", "تكنولوجيا مالية"), ("ar", "عملة مشفرة"),
    ],
    "Psychologie": [
        ("fr", "Intelligence émotionnelle"), ("fr", "Biais cognitif"), ("fr", "Procrastination"),
        ("fr", "Stress"), ("fr", "Résilience (psychologie)"), ("fr", "Thérapie cognitivo-comportementale"),
        ("fr", "Pleine conscience"), ("fr", "Motivation"), ("fr", "Syndrome de l'imposteur"),
        ("fr", "Estime de soi"), ("fr", "Mémoire (psychologie)"), ("fr", "Psychologie positive"),
        ("fr", "Anxiété"), ("fr", "Sommeil"), ("fr", "Empathie"), ("fr", "Effet Dunning-Kruger"),
        ("en", "Growth mindset"), ("en", "Flow (psychology)"), ("en", "Cognitive dissonance"),
        ("en", "Habit"), ("ar", "علم النفس"), ("ar", "ذكاء عاطفي"), ("ar", "ضغط نفسي"),
    ],
    "Tech & Startups": [
        ("fr", "Start-up"), ("fr", "Intelligence artificielle"), ("fr", "Apprentissage automatique"),
        ("fr", "Cybersécurité"), ("fr", "Informatique en nuage"), ("fr", "Logiciel libre"),
        ("fr", "Capital-risque"), ("fr", "Entrepreneuriat"), ("fr", "Télétravail"),
        ("en", "Lean startup"), ("en", "Open-source software"), ("fr", "Économie numérique"),
    ],
    "Culture & Patrimoine": [
        ("fr", "Médina de Tunis"), ("fr", "Carthage"), ("fr", "Sidi Bou Saïd"), ("fr", "Dougga"),
        ("fr", "Amphithéâtre d'El Jem"), ("fr", "Kairouan"), ("fr", "Grande Mosquée de Kairouan"),
        ("fr", "Musée national du Bardo (Tunisie)"), ("fr", "Ibn Khaldoun"), ("fr", "Abou el Kacem Chebbi"),
        ("fr", "Malouf"), ("fr", "Poterie de Nabeul"), ("fr", "Festival international de Carthage"),
        ("fr", "Journées cinématographiques de Carthage"), ("fr", "Langue arabe tunisienne"),
        ("fr", "Mosaïque romaine"), ("fr", "Fouta (tissu)"), ("fr", "Margoum"),
        ("ar", "جامع الزيتونة"), ("ar", "ابن خلدون"), ("en", "Bardo National Museum (Tunisia)"),
    ],
    "Voyage": [
        ("fr", "Djerba"), ("fr", "Tozeur"), ("fr", "Douz"), ("fr", "Matmata"), ("fr", "Tabarka"),
        ("fr", "Hammamet"), ("fr", "Sousse"), ("fr", "Monastir (Tunisie)"), ("fr", "Bizerte"),
        ("fr", "Mahdia"), ("fr", "Sfax"), ("fr", "Parc national d'Ichkeul"), ("fr", "Ksar Ghilane"),
        ("fr", "Chott el-Djérid"), ("fr", "Gabès"), ("fr", "Cap Bon"), ("fr", "Nabeul"),
        ("en", "Sahara"), ("fr", "Oasis de montagne de Chebika"), ("ar", "جربة"), ("ar", "توزر"),
    ],
    "Cuisine": [
        ("fr", "Cuisine tunisienne"), ("fr", "Couscous"), ("fr", "Harissa"), ("fr", "Brik"),
        ("fr", "Makroud"), ("fr", "Lablabi"), ("fr", "Chakchouka"), ("fr", "Huile d'olive"),
        ("fr", "Datte"), ("fr", "Thé à la menthe"), ("fr", "Ojja"), ("fr", "Bsissa"),
        ("fr", "Mloukhia"), ("ar", "المطبخ التونسي"), ("en", "Tunisian cuisine"),
    ],
    "Éducation": [
        ("fr", "Apprentissage"), ("fr", "Pédagogie"), ("fr", "Éducation (Tunisie)"),
        ("fr", "Université de Tunis"), ("fr", "Méthode Montessori"), ("fr", "Apprentissage tout au long de la vie"),
        ("fr", "Lecture rapide"), ("fr", "Mémorisation"), ("en", "Spaced repetition"),
        ("en", "Active learning"), ("fr", "Carte mentale"), ("fr", "Bibliothèque"),
    ],
    "Santé & bien-être": [
        ("fr", "Alimentation méditerranéenne"), ("fr", "Activité physique"), ("fr", "Méditation"),
        ("fr", "Yoga"), ("fr", "Hygiène de vie"), ("fr", "Hydratation"), ("fr", "Marche à pied"),
        ("fr", "Vitamine D"), ("fr", "Jeûne"), ("fr", "Santé mentale"), ("fr", "Burn-out"),
        ("fr", "Équilibre entre vie professionnelle et vie privée"),
    ],
    "Sport": [
        ("fr", "Football en Tunisie"), ("fr", "Équipe de Tunisie de football"), ("fr", "Espérance sportive de Tunis"),
        ("fr", "Club africain (football)"), ("fr", "Ons Jabeur"), ("fr", "Oussama Mellouli"),
        ("fr", "Handball"), ("fr", "Course à pied"), ("fr", "Jeux méditerranéens"),
        ("fr", "Padel"), ("fr", "Natation"), ("fr", "Randonnée"),
    ],
    "Environnement": [
        ("fr", "Énergie solaire"), ("fr", "Désertification"), ("fr", "Gestion de l'eau"),
        ("fr", "Recyclage"), ("fr", "Économie circulaire"), ("fr", "Agriculture biologique"),
        ("fr", "Forêt de Tunisie"), ("fr", "Biodiversité"), ("fr", "Changement climatique"),
        ("fr", "Mer Méditerranée"), ("fr", "Permaculture"), ("fr", "Compostage"),
    ],
    "Livres & littérature": [
        ("fr", "Albert Memmi"), ("fr", "Mahmoud Messaadi"), ("fr", "Littérature tunisienne"), ("fr", "Naguib Mahfouz"),
        ("fr", "Les Mille et Une Nuits"), ("fr", "Taha Hussein"), ("fr", "Victor Hugo"), ("fr", "Albert Camus"),
        ("fr", "Le Petit Prince"), ("fr", "Poésie arabe"), ("fr", "Calligraphie arabe"), ("fr", "Roman (littérature)"),
        ("fr", "Bibliothèque nationale de Tunisie"), ("fr", "Khalil Gibran"), ("en", "Arabic literature"),
        ("en", "Reading"), ("ar", "أبو القاسم الشابي"), ("ar", "طه حسين"), ("ar", "ألف ليلة وليلة"),
    ],
}


def clean(text: str) -> str:
    text = re.sub(r"\n{3,}", "\n\n", text.replace("\r", "")).strip()
    # drop trailing reference-like sections and cut at a paragraph boundary
    text = re.split(r"\n\n(?:Notes et références|Voir aussi|Liens externes|Bibliographie|See also|References|External links)\b", text)[0]
    if len(text) <= MAX_CHARS:
        return text
    cut = text.rfind("\n\n", 0, MAX_CHARS)
    return text[: cut if cut > 800 else MAX_CHARS].strip()


def get(lang: str, title: str):
    """GET with patience: Wikipedia answers 429 when asked too fast, so wait as long as it says and retry."""
    for attempt in range(6):
        r = requests.get(f"https://{lang}.wikipedia.org/w/api.php", headers=HEADERS, timeout=30, params={
            "action": "query", "prop": "extracts|info", "inprop": "url", "explaintext": 1,
            "exsectionformat": "plain", "titles": title, "format": "json", "redirects": 1})
        if r.status_code != 429:
            r.raise_for_status()
            return r
        time.sleep(min(int(r.headers.get("Retry-After", "10")), 60) + attempt * 5)
    raise RuntimeError("still rate limited")


def fetch(lang: str, title: str):
    r = get(lang, title)
    page = next(iter(r.json()["query"]["pages"].values()))
    if "missing" in page or not page.get("extract"):
        return None
    body = clean(page["extract"])
    if len(body) < 500:
        return None
    return {"lang": lang, "title": page["title"], "url": page["fullurl"], "body": body}


def main():
    target = Path(__file__).with_name("data").joinpath("wikipedia.json")
    out = json.loads(target.read_text(encoding="utf-8")) if target.exists() else []
    have = {(a["category"], a["lang"], a["asked"]) for a in out if "asked" in a}
    missing = []
    for category, topics in TOPICS.items():
        for lang, title in topics:
            if (category, lang, title) in have:
                continue
            try:
                art = fetch(lang, title)
            except Exception as e:  # network hiccup: report and carry on
                print("ERR ", lang, title, e); missing.append((lang, title)); continue
            if art is None:
                print("skip", lang, title); missing.append((lang, title)); continue
            art["category"] = category
            art["asked"] = title
            out.append(art)
            target.write_text(json.dumps(out, ensure_ascii=False, indent=1), encoding="utf-8")
            time.sleep(1.2)
        print(category, sum(1 for a in out if a["category"] == category))
    target.write_text(json.dumps(out, ensure_ascii=False, indent=1), encoding="utf-8")
    print("saved", len(out), "articles;", len(missing), "skipped")


if __name__ == "__main__":
    sys.stdout.reconfigure(encoding="utf-8")
    main()
