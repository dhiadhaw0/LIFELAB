"""Real books for the Read module: titles and authors are real, page counts are approximate (editions differ).
No cover art or quotation from in-copyright books is used."""

# (title, author, category, approximate pages)
BOOKS = [
    # Tunisia and the Arab world
    ("La Statue de sel", "Albert Memmi", "Roman", 250),
    ("Al-Muqaddima (Prolégomènes)", "Ibn Khaldoun", "Histoire", 620),
    ("Aghani al-Hayat (Chants de vie)", "Abou el Kacem Chebbi", "Poésie", 160),
    ("As-Sudd (Le Barrage)", "Mahmoud Messadi", "Roman", 150),
    ("Les Mille et Une Nuits", "Anonyme", "Contes", 640),
    ("Le Prophète", "Khalil Gibran", "Poésie", 130),
    ("Kalila et Dimna", "Ibn al-Muqaffa", "Contes", 320),
    ("Les Rubayat", "Omar Khayyam", "Poésie", 110),
    ("Al-Ayyam (Les Jours)", "Taha Hussein", "Autobiographie", 400),
    ("Les Fils de notre quartier", "Naguib Mahfouz", "Roman", 500),
    ("La Trilogie du Caire", "Naguib Mahfouz", "Roman", 1300),
    ("Saison de la migration vers le Nord", "Tayeb Salih", "Roman", 170),
    ("Persepolis", "Marjane Satrapi", "Bande dessinée", 350),
    # World classics
    ("Les Misérables", "Victor Hugo", "Classique", 1500),
    ("Notre-Dame de Paris", "Victor Hugo", "Classique", 600),
    ("Le Petit Prince", "Antoine de Saint-Exupéry", "Classique", 100),
    ("L'Étranger", "Albert Camus", "Roman", 150),
    ("La Peste", "Albert Camus", "Roman", 330),
    ("Madame Bovary", "Gustave Flaubert", "Classique", 420),
    ("Les Fleurs du mal", "Charles Baudelaire", "Poésie", 250),
    ("Bel-Ami", "Guy de Maupassant", "Classique", 400),
    ("Le Rouge et le Noir", "Stendhal", "Classique", 600),
    ("Germinal", "Émile Zola", "Classique", 500),
    ("Candide", "Voltaire", "Philosophie", 120),
    ("Le Comte de Monte-Cristo", "Alexandre Dumas", "Aventure", 1300),
    ("Les Trois Mousquetaires", "Alexandre Dumas", "Aventure", 700),
    ("Le Tour du monde en quatre-vingts jours", "Jules Verne", "Aventure", 300),
    ("Vingt mille lieues sous les mers", "Jules Verne", "Science-fiction", 450),
    ("Crime et Châtiment", "Fiodor Dostoïevski", "Classique", 700),
    ("Les Frères Karamazov", "Fiodor Dostoïevski", "Classique", 900),
    ("Anna Karénine", "Léon Tolstoï", "Classique", 900),
    ("Don Quichotte", "Miguel de Cervantès", "Classique", 1000),
    ("Orgueil et Préjugés", "Jane Austen", "Classique", 400),
    ("Le Vieil Homme et la mer", "Ernest Hemingway", "Roman", 130),
    ("Cent ans de solitude", "Gabriel García Márquez", "Roman", 450),
    ("L'Alchimiste", "Paulo Coelho", "Roman", 200),
    ("Le Journal d'Anne Frank", "Anne Frank", "Témoignage", 280),
    ("Alice au pays des merveilles", "Lewis Carroll", "Jeunesse", 200),
    ("Le Hobbit", "J. R. R. Tolkien", "Fantasy", 330),
    ("Le Seigneur des anneaux", "J. R. R. Tolkien", "Fantasy", 1200),
    ("Harry Potter à l'école des sorciers", "J. K. Rowling", "Fantasy", 320),
    # Science fiction
    ("1984", "George Orwell", "Science-fiction", 330),
    ("La Ferme des animaux", "George Orwell", "Roman", 140),
    ("Fahrenheit 451", "Ray Bradbury", "Science-fiction", 200),
    ("Le Meilleur des mondes", "Aldous Huxley", "Science-fiction", 300),
    ("Dune", "Frank Herbert", "Science-fiction", 700),
    ("Fondation", "Isaac Asimov", "Science-fiction", 300),
    # Psychology and personal development
    ("Thinking, Fast and Slow", "Daniel Kahneman", "Psychologie", 500),
    ("Man's Search for Meaning", "Viktor Frankl", "Psychologie", 160),
    ("Mindset", "Carol Dweck", "Psychologie", 280),
    ("Flow", "Mihaly Csikszentmihalyi", "Psychologie", 300),
    ("Emotional Intelligence", "Daniel Goleman", "Psychologie", 350),
    ("Influence", "Robert Cialdini", "Psychologie", 320),
    ("Atomic Habits", "James Clear", "Développement personnel", 320),
    ("Deep Work", "Cal Newport", "Développement personnel", 300),
    ("Les Quatre Accords toltèques", "Don Miguel Ruiz", "Développement personnel", 150),
    ("Le Pouvoir du moment présent", "Eckhart Tolle", "Développement personnel", 230),
    # Philosophy and history
    ("Pensées pour moi-même", "Marc Aurèle", "Philosophie", 200),
    ("Lettres à Lucilius", "Sénèque", "Philosophie", 400),
    ("Le Prince", "Machiavel", "Philosophie", 160),
    ("L'Art de la guerre", "Sun Tzu", "Philosophie", 130),
    ("Lettres persanes", "Montesquieu", "Philosophie", 300),
    ("Sapiens", "Yuval Noah Harari", "Histoire", 480),
    ("Homo Deus", "Yuval Noah Harari", "Histoire", 450),
    # Money, business and technology
    ("The Psychology of Money", "Morgan Housel", "Économie & finance", 250),
    ("Rich Dad Poor Dad", "Robert Kiyosaki", "Économie & finance", 250),
    ("The Intelligent Investor", "Benjamin Graham", "Économie & finance", 640),
    ("The Lean Startup", "Eric Ries", "Entrepreneuriat", 300),
    ("Zero to One", "Peter Thiel", "Entrepreneuriat", 220),
    ("Clean Code", "Robert C. Martin", "Technologie", 450),
    ("The Pragmatic Programmer", "Andrew Hunt et David Thomas", "Technologie", 350),
    ("Designing Data-Intensive Applications", "Martin Kleppmann", "Technologie", 600),
    ("Don't Make Me Think", "Steve Krug", "Design", 200),
    ("The Design of Everyday Things", "Don Norman", "Design", 370),
    # Science and biography
    ("Une brève histoire du temps", "Stephen Hawking", "Science", 250),
    ("Cosmos", "Carl Sagan", "Science", 400),
    ("Educated", "Tara Westover", "Autobiographie", 350),
    ("Becoming", "Michelle Obama", "Autobiographie", 450),
    ("Long Walk to Freedom", "Nelson Mandela", "Autobiographie", 750),
    ("Hamlet", "William Shakespeare", "Théâtre", 200),
    ("L'Odyssée", "Homère", "Classique", 400),
]

# Short, generic reviews: they say how the reading felt, not what the book contains.
REVIEWS = {
    "fr": {
        5: ["Un livre qui m'a marqué durablement. Je le relirai.", "Coup de cœur total, impossible de le lâcher.",
            "À lire au moins une fois dans sa vie, selon moi."],
        4: ["Très bonne lecture, quelques longueurs mais ça vaut le détour.", "Je le recommande, surtout pour le style.",
            "Une lecture enrichissante qui donne à réfléchir."],
        3: ["Correct, sans plus. J'attendais un peu mieux.", "Intéressant par moments, inégal dans l'ensemble."],
        2: ["Je n'ai pas accroché, peut-être pas le bon moment."],
    },
    "en": {
        5: ["One of those books that stays with you. Will read again.", "Could not put it down."],
        4: ["A rewarding read with a few slow stretches.", "Recommended, mostly for the writing."],
        3: ["Fine, but I expected a bit more.", "Uneven, with some great chapters."],
        2: ["Did not click with me, maybe the wrong moment."],
    },
    "ar": {
        5: ["كتاب ترك فيّ أثرًا كبيرًا، سأعيد قراءته.", "لم أستطع تركه قبل أن أنهيه."],
        4: ["قراءة ممتعة ومفيدة، أنصح بها.", "أسلوب جميل وأفكار تستحق التأمل."],
        3: ["جيد لكنني توقعت أكثر.", "مقبول، فيه فصول رائعة وأخرى عادية."],
        2: ["لم أنسجم معه، ربما ليس الوقت المناسب."],
    },
}

NOTES = {
    "fr": ["À relire : le passage sur la patience.", "Idée à tester cette semaine.", "Très bon chapitre, à partager avec un ami.",
           "Je note le vocabulaire nouveau pour ne pas l'oublier.", "Ce passage m'a rappelé une discussion en famille."],
    "en": ["Worth re-reading: the part on patience.", "An idea to try this week.", "Great chapter, will share it.",
           "New vocabulary to remember."],
    "ar": ["فقرة تستحق إعادة القراءة.", "فكرة سأجرّبها هذا الأسبوع.", "فصل رائع سأشاركه مع صديق."],
}

# Quotations only from texts in the public domain (author died more than 70 years ago).
QUOTES = [
    ("إذا الشعب يومًا أراد الحياة فلا بدّ أن يستجيب القدر", "Abou el Kacem Chebbi, Irada al-Hayat", "ar"),
    ("Le temps est la matière dont la vie est faite.", "Attribué à Benjamin Franklin", "fr"),
    ("Ce n'est pas parce que les choses sont difficiles que nous n'osons pas, c'est parce que nous n'osons pas qu'elles sont difficiles.",
     "Sénèque", "fr"),
    ("You have power over your mind, not outside events. Realize this, and you will find strength.", "Marcus Aurelius, Meditations", "en"),
]

LISTS = [
    ("À lire cet été", "Les livres que je garde pour les longues soirées."),
    ("Classiques à rattraper", "Ceux que tout le monde a lus sauf moi."),
    ("Pour mieux comprendre l'argent", "Finance personnelle et investissement."),
    ("Psychologie du quotidien", "Comprendre ses habitudes et ses émotions."),
    ("Littérature arabe et tunisienne", "Voix d'ici et d'ailleurs."),
    ("Science-fiction", "Futurs possibles et mondes imaginaires."),
    ("Pour apprendre à coder", "Livres techniques indispensables."),
]
