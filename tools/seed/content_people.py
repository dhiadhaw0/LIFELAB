"""Fictional Tunisian personas for the demo data. Every name is invented by combining common first and family names."""

FIRST_M = ["Ahmed", "Mohamed", "Yassine", "Amine", "Skander", "Aymen", "Wael", "Hatem", "Mehdi", "Oussama", "Slim",
           "Fares", "Anis", "Nizar", "Khalil", "Rami", "Sami", "Marwen", "Bilel", "Iheb", "Houssem", "Walid", "Zied",
           "Taha", "Ghassen", "Seifeddine", "Achraf", "Firas", "Moez", "Karim", "Hedi", "Adel", "Lotfi", "Raouf"]
FIRST_F = ["Ines", "Yasmine", "Rania", "Sarra", "Amel", "Nour", "Mariem", "Salma", "Fatma", "Emna", "Rim", "Hela",
           "Syrine", "Ghada", "Dorra", "Asma", "Cyrine", "Olfa", "Lamia", "Eya", "Khaoula", "Marwa", "Takwa", "Wafa",
           "Imen", "Nesrine", "Rahma", "Haifa", "Sonia", "Amira", "Chaima", "Molka", "Houda", "Jihen", "Nadia"]
LAST = ["Ben Salah", "Trabelsi", "Mejri", "Gharbi", "Chaabane", "Ben Ammar", "Hammami", "Mansouri", "Jlassi", "Ayari",
        "Saidi", "Zouari", "Karoui", "Bouzid", "Belhaj", "Dridi", "Khemiri", "Mzoughi", "Sfaxi", "Ferchichi", "Jemli",
        "Louati", "Souissi", "Tlili", "Haddad", "Ouerghi", "Chebbi", "Ben Youssef", "Ben Romdhane", "Rezgui", "Kefi",
        "Maaloul", "Naceur", "Ben Hassine", "Abidi", "Zaidi", "Bouslama", "Ghanmi", "Slimani", "Ben Abdallah",
        "Hamdi", "Bejaoui", "Lahmar", "Mabrouk", "Kooli", "Ben Slimane", "Jaziri", "Mhiri", "Barhoumi", "Triki"]

# (French, Arabic-script) city pairs the bios draw from
CITIES = [("Tunis", "تونس"), ("Sfax", "صفاقس"), ("Sousse", "سوسة"), ("Bizerte", "بنزرت"), ("Nabeul", "نابل"),
          ("Kairouan", "القيروان"), ("Gabès", "قابس"), ("Monastir", "المنستير"), ("Mahdia", "المهدية"),
          ("Djerba", "جربة"), ("Tozeur", "توزر"), ("Ariana", "أريانة"), ("La Marsa", "المرسى"), ("Ben Arous", "بن عروس"),
          ("Béja", "باجة"), ("Jendouba", "جندوبة"), ("Gafsa", "قفصة"), ("Hammamet", "الحمامات"), ("Médenine", "مدنين"),
          ("Le Kef", "الكاف")]

JOBS_FR = ["étudiant(e) en informatique", "développeur(se) web", "médecin", "enseignant(e)", "designer graphique",
           "ingénieur(e) en télécommunications", "comptable", "étudiant(e) en médecine", "entrepreneur(e)", "journaliste",
           "architecte", "photographe amateur", "pharmacien(ne)", "consultant(e) en finance", "traducteur(trice)",
           "chercheur(se) en psychologie", "analyste de données", "professeur(e) de français", "chef cuisinier",
           "étudiant(e) en droit", "ingénieur(e) agronome", "community manager", "avocat(e)", "artisan(e)"]
JOBS_EN = ["a software engineer", "a medical student", "a teacher", "a graphic designer", "a product manager",
           "a data analyst", "a freelance writer", "a startup founder", "a nurse", "an architect",
           "a pharmacist", "a language student", "a finance consultant", "a photographer"]
JOBS_AR = ["طالب هندسة", "مطوّر ويب", "طبيب", "أستاذ", "مصمّم غرافيك", "مهندس اتصالات", "محاسب", "طالب طب",
           "رائد أعمال", "صحفي", "مهندس معماري", "مصوّر هاوٍ", "صيدلي", "مترجم", "محلّل بيانات", "طاهٍ",
           "طالب حقوق", "مهندس فلاحي", "حِرفي"]

INTERESTS_FR = ["la lecture", "la randonnée", "la cuisine", "la photo", "le football", "la musique", "l'écriture",
                "l'entrepreneuriat", "la psychologie", "la finance personnelle", "le voyage", "le cinéma",
                "le jardinage", "le café", "les échecs", "le running", "la calligraphie", "l'histoire de Carthage"]
INTERESTS_EN = ["reading", "hiking", "cooking", "photography", "football", "music", "writing", "startups",
                "psychology", "personal finance", "travel", "film", "gardening", "coffee", "chess", "running"]
INTERESTS_AR = ["القراءة", "المشي في الطبيعة", "الطبخ", "التصوير", "كرة القدم", "الموسيقى", "الكتابة", "ريادة الأعمال",
                "علم النفس", "المالية الشخصية", "السفر", "السينما", "الزراعة", "القهوة", "الشطرنج", "الجري", "الخط العربي"]


def bio(rng, lang: str, city: tuple) -> str:
    """A short first-person bio in the person's main language."""
    if lang == "ar":
        return (f"{rng.choice(JOBS_AR)} من {city[1]}. أحب {rng.choice(INTERESTS_AR)} و{rng.choice(INTERESTS_AR)}. "
                f"أكتب هنا ما أتعلّمه كل يوم.")
    if lang == "en":
        return (f"{rng.choice(JOBS_EN).capitalize()} based in {city[0]}. Into {rng.choice(INTERESTS_EN)} and "
                f"{rng.choice(INTERESTS_EN)}. Writing down what I learn along the way.")
    return (f"{rng.choice(JOBS_FR).capitalize()} à {city[0]}. Passionné(e) par {rng.choice(INTERESTS_FR)} et par "
            f"{rng.choice(INTERESTS_FR)}. Je note ici ce que j'apprends au fil des jours.")
