"""Original articles written for the demo: personal-voice pieces, no copied text and no invented statistics.
Each is (lang, category, title, subtitle, body, tags)."""

ARTICLES = [
    ("fr", "Voyage", "Mon premier café à Sidi Bou Saïd, et ce que j'ai appris sur la lenteur",
     "Une matinée sans montre dans le village blanc et bleu.",
     """J'y suis monté un jeudi matin, avant les groupes de visiteurs. Les ruelles étaient encore fraîches, les portes bleues à peine ouvertes, et l'odeur du jasmin se mêlait à celle du café.

Je me suis assis à une petite table avec un thé aux pignons et je n'ai rien fait pendant quarante minutes. Pas de téléphone, pas de liste. Au début c'était presque inconfortable : j'avais l'habitude de remplir chaque minute.

Puis j'ai remarqué des détails. La lumière sur les murs chaulés, un chat qui surveillait la terrasse, le bruit lointain de la mer en bas. Rien d'extraordinaire, mais je me suis senti présent.

Ce que j'en retiens : la lenteur n'est pas du temps perdu, c'est de l'attention récupérée. J'essaie désormais de garder une matinée par semaine « sans objectif ». Et vous, quel est votre endroit pour ralentir ?""",
     ["voyage", "sidi bou said", "slow living"]),
    ("fr", "Psychologie", "Comment j'ai arrêté de tout repousser au lendemain",
     "Pas une méthode miracle : trois petits ajustements qui ont tenu.",
     """Pendant des années, j'ai cru que je procrastinais par paresse. En réalité, je repoussais surtout ce qui me faisait peur : un mail délicat, un dossier flou, une conversation à avoir.

Premier ajustement : découper. « Écrire le rapport » est une montagne ; « écrire le titre et trois puces » est faisable en dix minutes. Une fois lancé, le plus dur est derrière.

Deuxième ajustement : fixer l'heure et le lieu à l'avance. « Demain, 9 h, bureau, ouvrir le fichier. » Mon cerveau n'a plus à décider, il exécute.

Troisième ajustement : me pardonner. Quand je dérape, je ne me répète pas que je suis nul ; je me demande ce qui m'a bloqué. C'est étonnamment efficace.

Rien de magique, mais depuis six mois je finis plus souvent mes journées avec le sentiment d'avoir avancé.""",
     ["psychologie", "productivité", "habitudes"]),
    ("fr", "Fintech", "Le paiement mobile peut-il simplifier le quotidien en Tunisie ?",
     "Une réflexion de simple utilisateur, sans prétention d'expert.",
     """Je ne suis pas économiste, seulement quelqu'un qui paie ses courses, son transport et ses factures au quotidien. Alors voici ce que j'aimerais voir se généraliser, côté utilisateur.

D'abord la simplicité : pouvoir payer chez le boulanger ou le taxi sans monnaie à rendre ni lecteur compliqué. Ensuite la confiance : savoir à tout moment où va l'argent, avoir un reçu clair, pouvoir contester une erreur facilement.

Il y a aussi l'inclusion : une solution utile est une solution que ma grand-mère comprend, y compris en arabe, y compris sans smartphone dernier cri.

Enfin la sécurité. Les services financiers doivent protéger les données des utilisateurs avant de séduire par leurs promotions.

Ce billet n'est pas un avis d'expert mais un point de départ. Quels services utilisez-vous déjà, et qu'est-ce qui vous manque encore ?""",
     ["fintech", "paiement mobile", "tunisie"]),
    ("fr", "Tech & Startups", "Trois leçons de mon premier projet de startup (qui n'a pas marché)",
     "Ce que j'aurais voulu savoir avant de coder pendant six mois.",
     """Mon premier projet est mort au bout de huit mois. Je ne le regrette pas, mais voici ce que j'aurais voulu comprendre plus tôt.

Un : parler aux utilisateurs avant d'écrire une ligne de code. J'ai construit six mois une application que personne n'avait demandée, avec de belles fonctionnalités et zéro utilisateur.

Deux : choisir un problème que l'on vit soi-même. Quand on connaît la douleur, on sait quoi simplifier ; sinon on devine.

Trois : s'entourer. Mon associé et moi ne parlions presque pas à d'autres entrepreneurs. Les communautés de Tunis, de Sfax ou de Sousse organisent des rencontres : j'aurais dû y aller dès le premier mois.

Aujourd'hui je travaille sur un nouveau projet, plus petit, plus testé. Échouer vite, c'est surtout apprendre vite.""",
     ["startup", "entrepreneuriat", "apprentissage"]),
    ("fr", "Cuisine", "Le lablabi du dimanche : une recette, une mémoire",
     "Pois chiches, pain rassis et souvenirs d'hiver.",
     """Chez nous, le lablabi se mange l'hiver, quand il fait froid et que la maison sent le cumin. C'est un plat simple, qui réconforte.

Pour quatre personnes : des pois chiches trempés la veille et cuits longtemps avec de l'ail, du cumin et un peu de sel. Dans chaque bol, on casse du pain rassis, on verse le bouillon chaud, puis on ajoute un filet d'huile d'olive, de la harissa, un peu de citron.

Les garnitures font la fête : un œuf, du thon, des câpres, des olives. Chacun compose son bol comme il l'aime.

Mon père dit qu'un bon lablabi se juge à la qualité du pain et à la patience de celui qui le cuit. Chaque fois que j'en prépare, je pense à lui.""",
     ["cuisine", "lablabi", "recette"]),
    ("fr", "Éducation", "Réviser sans s'épuiser : ma méthode de cartes de révision",
     "Moins d'heures, plus de mémoire.",
     """En deuxième année, je relisais mes cours trois fois et j'oubliais tout le jour de l'examen. Ce qui a changé ma façon de réviser, ce sont les cartes.

Le principe : une question d'un côté, la réponse de l'autre. On se teste au lieu de relire. Les cartes ratées reviennent souvent, les réussies plus rarement : c'est ce qu'on appelle la répétition espacée.

Quelques règles : une seule idée par carte, des phrases courtes, des exemples concrets. Vingt minutes par jour valent mieux qu'un marathon la veille.

J'ajoute aussi une pause : marcher dix minutes entre deux séances. Mon sommeil, ma concentration et mes notes ont tous progressé. Essayez deux semaines et dites-moi ce que vous en pensez.""",
     ["études", "révisions", "mémoire"]),
    ("fr", "Sport", "Courir au lever du soleil sur la corniche de La Marsa",
     "Cinq kilomètres, une playlist et la mer en fond.",
     """Je me suis mis à courir il y a un an, sans conviction. Aujourd'hui, c'est mon moment préféré de la semaine.

Le plus dur est de sortir du lit. Je prépare mes affaires la veille, je bois un verre d'eau, et je pars avant d'avoir le temps de réfléchir. Après dix minutes, le corps suit.

La corniche à cette heure-là est calme : quelques pêcheurs, des marcheurs, la mer qui change de couleur. Je ne cherche pas la performance, juste la régularité : trois sorties par semaine, cinq kilomètres, à mon rythme.

Ce que cela m'apporte : de l'énergie pour la journée, un esprit plus clair, et une petite fierté d'avoir commencé tôt. Si vous hésitez, commencez par quinze minutes de marche rapide.""",
     ["sport", "course à pied", "bien-être"]),
    ("fr", "Santé & bien-être", "Pourquoi je tiens un journal depuis un an",
     "Cinq minutes chaque soir, sans filtre.",
     """Je ne suis pas écrivain, et mon journal n'est lisible que par moi. Pourtant, c'est devenu mon rituel le plus utile.

Chaque soir, je note trois choses : ce qui s'est bien passé, ce qui m'a pesé, ce que je ferai demain. Rien de plus. Cinq minutes suffisent.

Au bout de quelques semaines, des motifs apparaissent. Je vois les jours où je dors mal, les personnes qui me font du bien, les situations qui m'épuisent. Écrire met de la distance et aide à choisir plutôt qu'à subir.

Si vous voulez essayer, ne cherchez pas la belle phrase. Écrivez comme vous parlez. L'important, c'est de revenir le lendemain.""",
     ["journal", "bien-être", "habitudes"]),
    ("fr", "Environnement", "Planter des oliviers : petit guide pour le jardinier débutant",
     "Un arbre patient pour un jardin durable.",
     """L'olivier fait partie de notre paysage depuis toujours, et il pardonne beaucoup d'erreurs, ce qui en fait un bon arbre pour débuter.

Choisissez un emplacement très ensoleillé et un sol qui draine bien : il déteste avoir les racines dans l'eau. Plantez de préférence en automne ou au début du printemps, arrosez généreusement la première année, puis espacez.

Taillez légèrement pour aérer le centre de l'arbre et laisser la lumière entrer. Inutile d'en faire trop.

Ne comptez pas sur une récolte immédiate : il faut quelques années. Mais voir pousser quelque chose que l'on a planté soi-même est un plaisir qui vaut l'attente.""",
     ["jardinage", "olivier", "nature"]),
    ("ar", "Voyage", "ليلة في الصحراء: رحلة إلى الجنوب التونسي",
     "نجوم كثيرة وصمت لا يُنسى.",
     """كنت دائمًا أسمع عن الجنوب التونسي، لكنني لم أتخيل أن يكون بهذا الجمال. انطلقنا صباحًا من توزر، وبعد ساعات من الطريق وصلنا إلى كثبان الرمل الذهبية.

عند الغروب صعدنا إحدى الكثبان وجلسنا نراقب تغيّر الألوان. لم نكن نتكلم كثيرًا، فالمكان يغني عن الكلام.

في الليل أشعلنا نارًا صغيرة وتناولنا خبزًا مطبوخًا في الرمل وشايًا ساخنًا. وحين رفعت رأسي رأيت من النجوم أكثر مما رأيت في حياتي كلها.

عدت من الرحلة وفي قلبي هدوء غريب. أنصح كل من يعيش في المدينة بأن يجرّب ليلة واحدة في الصحراء.""",
     ["سفر", "صحراء", "الجنوب التونسي"]),
    ("ar", "Éducation", "كيف أنظّم وقتي بين الدراسة والعمل",
     "تجربة طالب يعمل بدوام جزئي.",
     """منذ سنتين وأنا أدرس وأعمل في الوقت نفسه، وتعلّمت أن التنظيم هو الفرق بين الضغط والراحة.

أول ما فعلته أنني كتبت جدولي الأسبوعي كاملًا: المحاضرات، ساعات العمل، وقت المراجعة، وحتى وقت الراحة. حين أراه مكتوبًا أعرف ما هو ممكن وما هو غير ممكن.

ثانيًا، أختار ثلاث مهام أساسية لكل يوم فقط. إذا أنجزتها أشعر بالرضا حتى لو لم أنهِ كل شيء.

ثالثًا، لا أضحّي بالنوم. جرّبت السهر فكانت النتيجة سيئة في الدراسة والعمل معًا.

لا توجد وصفة واحدة تناسب الجميع، لكن البدء بجدول بسيط يغيّر الكثير.""",
     ["دراسة", "تنظيم الوقت", "طلبة"]),
    ("ar", "Culture & Patrimoine", "قهوة الصباح في المدينة العتيقة",
     "تفاصيل صغيرة من أزقة تونس القديمة.",
     """أحب أن أبدأ يوم الجمعة بالمشي في المدينة العتيقة قبل أن يمتلئ السوق بالناس. تكون الأبواب نصف مفتوحة، والبائعون يرتّبون بضاعتهم، ورائحة القهوة تنتشر في الأزقة.

أجلس في مقهى صغير قرب جامع الزيتونة وأطلب قهوتي وأراقب الحياة. هناك من يقرأ الجريدة، وهناك من يتحدث مع جاره بصوت منخفض.

في هذه الأزقة أشعر بأن للزمن إيقاعًا مختلفًا. البيوت القديمة والأقواس والنقوش تحكي قصصًا لا يعرفها إلا من يتمهّل.

أدعو كل من يزور تونس العاصمة إلى أن يخصّص صباحًا كاملًا لهذه الجولة.""",
     ["المدينة العتيقة", "تونس", "ثقافة"]),
    ("ar", "Fintech", "الادخار للشباب: بداية بسيطة",
     "لا تحتاج إلى راتب كبير لتبدأ.",
     """كثيرون يؤجلون الادخار بحجة أن الدخل قليل، لكنني تعلّمت أن العادة أهم من المبلغ.

ابدأ بنسبة صغيرة من أي مبلغ يصلك، حتى لو كانت قليلة، وضعها جانبًا فور وصولها قبل أن تنفقها. هكذا يصبح الادخار قرارًا لا يعتمد على ما يتبقى في نهاية الشهر.

سجّل مصاريفك لمدة شهر. ستفاجأ بمصاريف صغيرة تتكرر دون أن تنتبه لها.

وحدّد هدفًا واضحًا: صندوق للطوارئ أولًا، ثم شراء حاسوب أو سفر. الهدف المحدد يعطيك دافعًا للاستمرار.

هذه نصائح عامة من تجربتي الشخصية وليست استشارة مالية.""",
     ["ادخار", "مالية شخصية", "شباب"]),
    ("en", "Tech & Startups", "Notes from a remote developer in Sfax",
     "What working for teams abroad taught me about trust and time zones.",
     """Two years ago I started working remotely for a team two time zones away while living in Sfax. Here is what I wish someone had told me.

Write more than you think you need to. When nobody can lean over your desk, clear written updates replace most meetings. I now end every day with three lines: what I did, what blocks me, what comes next.

Protect your routine. Home can swallow the whole day if you let it. I have a fixed start, a real lunch break, and a walk after work.

Invest in your connection and your setup, including a backup plan for power or internet issues. Reliability builds trust faster than brilliance.

Finally, stay visible and curious. Share what you learn. The best opportunities I got came from people who had read something I wrote.""",
     ["remote work", "developer", "sfax"]),
    ("en", "Culture & Patrimoine", "Why I started reading in Arabic again",
     "After years of reading only in French and English.",
     """At school I read mostly in French, and at university in English. Somewhere along the way I stopped reading in Arabic for pleasure, and I did not notice until a friend lent me a novel.

The first pages were slow. My vocabulary felt rusty. But by the third chapter, something happened: the rhythm of the language came back, along with a feeling of being at home.

Now I read a few pages every evening, poetry as often as prose. I keep a notebook of words I had forgotten. It is a small habit, and it has made me feel more connected to my own culture.

If you grew up between languages like many of us, try reading in the one you neglect.""",
     ["reading", "arabic", "culture"]),
    ("en", "Fintech", "A beginner's guide to budgeting in dinars",
     "A simple system that does not need a spreadsheet degree.",
     """Budgeting sounds boring until you see how much it frees you up. Here is the simple system I use, in plain language.

Step one: write down your monthly income. Step two: list the fixed costs, such as rent, transport and phone. Step three: set aside a fixed amount for savings first, even a small one. What is left is what you can spend.

Track spending for a month, by hand or in an app, just to see where the money goes. Most people find two or three surprises.

Review once a week for five minutes. If a category keeps running over, adjust the plan instead of blaming yourself.

This is general personal advice, not financial advice. Start small and keep going.""",
     ["budget", "personal finance", "savings"]),
    ("en", "Psychologie", "What I learned from trying to build one small habit",
     "Two minutes a day, for sixty days.",
     """I wanted to read more, so I made a ridiculous rule: two minutes a day, no exceptions. If I only read for two minutes, that still counts.

Of course, most days I read for more. Starting was the hard part, and the tiny target removed the resistance. I tied it to something I already did every evening, making tea.

I also marked each day on a calendar. Seeing a chain of ticks grow made me not want to break it, and when I did miss a day I simply restarted the next day.

After sixty days I did not need the rules anymore. The habit had its own momentum. Start smaller than feels reasonable.""",
     ["habits", "psychology", "reading"]),
]

# Written for the showcase account (a fully populated demo profile).
SHOWCASE = [
    ("fr", "Fintech", "Ouvrir son premier compte d'épargne : les questions à se poser",
     "Avant de choisir, quelques repères simples.",
     """Ouvrir un compte d'épargne n'est pas compliqué, mais c'est une décision qui mérite quelques questions.

À quoi sert cet argent ? Un fonds d'urgence doit rester disponible à tout moment ; un projet dans deux ans ne se gère pas comme une retraite dans trente ans.

Quels sont les frais et les conditions ? Regardez les frais de tenue de compte, les plafonds de dépôt et la facilité de retrait.

Qui garantit mes dépôts, et qui peut m'expliquer le produit en termes clairs ? Une bonne banque ou un bon service répond sans jargon.

Enfin, automatisez : un virement le jour de la paie rend l'épargne régulière sans effort. Ce texte est un repère général, pas un conseil financier personnalisé.""",
     ["épargne", "fintech", "finances personnelles"]),
    ("fr", "Psychologie", "Le syndrome de l'imposteur : le reconnaître et l'apprivoiser",
     "Ce que j'ai compris en changeant de poste.",
     """Le jour de ma promotion, je n'ai pas ressenti de la fierté mais de la peur : et si l'on découvrait que je ne méritais pas cette place ?

J'ai appris que ce sentiment est très répandu, y compris chez des personnes très compétentes. Il ne prouve rien sur nos capacités, il révèle surtout notre exigence.

Trois choses m'ont aidé. Noter mes réussites concrètes, avec la date et ce que j'ai fait. En parler à un collègue : presque tout le monde a vécu cela. Et accepter de ne pas tout savoir : demander de l'aide est une compétence.

Le doute n'a pas disparu, mais il ne décide plus à ma place.""",
     ["psychologie", "confiance en soi", "travail"]),
    ("fr", "Livres & littérature", "Cinq livres qui m'ont réconcilié avec la lecture",
     "Pour ceux qui ne trouvent plus le temps ou l'envie.",
     """Il y a eu une période où je n'arrivais plus à terminer un livre. Voici ce qui m'a aidé à y revenir.

« Le Petit Prince » : court, relisible à tout âge. « La Statue de sel » d'Albert Memmi : une voix tunisienne qui parle de l'identité. « Aghani al-Hayat » d'Abou el Kacem Chebbi : de la poésie à lire à voix haute. « Atomic Habits » de James Clear : pour construire un rituel de lecture. « Sapiens » de Yuval Noah Harari : pour se remettre au long cours.

Mon conseil : commencer par des livres courts, lire dix pages par jour et ne pas culpabiliser d'abandonner un titre qui ne vous parle pas.""",
     ["livres", "lecture", "littérature"]),
    ("fr", "Voyage", "Un week-end à Tozeur : itinéraire en trois jours",
     "Palmeraie, dunes et architecture de briques.",
     """Jour 1 : arrivée à Tozeur en fin de matinée, déjeuner simple puis balade dans la palmeraie et le quartier d'Ouled el Hadef, avec ses façades de briques décorées. Thé à la menthe au coucher du soleil.

Jour 2 : départ tôt vers les oasis de montagne, puis route sur le chott el-Djérid. Le paysage change toutes les dix minutes. Retour pour le dîner.

Jour 3 : marché le matin, quelques dattes à rapporter, et dernier tour de l'oasis avant la route.

Conseils : emportez de l'eau, un chèche et des vêtements chauds pour la soirée. Le printemps et l'automne sont les saisons les plus agréables.""",
     ["voyage", "tozeur", "désert"]),
]

# Written for the owner's own account (neutral first person, no personal claims).
ADOPTED = [
    ("fr", "Fintech", "Startups financières : trois questions à se poser avant de se lancer",
     "Un point de départ pour les porteurs de projet.",
     """Une idée de service financier peut sembler simple sur le papier, mais trois questions reviennent toujours.

Quel problème précis résout-on, et pour qui ? « Faciliter les paiements » est trop large ; « permettre à un petit commerçant d'encaisser sans terminal coûteux » est un point de départ.

Quel est le cadre réglementaire ? Dans la finance, la conformité n'est pas un détail : mieux vaut la comprendre avant d'écrire la première ligne de code.

Comment gagne-t-on la confiance ? Un utilisateur confie de l'argent et des données ; la clarté, la sécurité et un support réactif comptent plus qu'une fonctionnalité de plus.

Ces questions ne remplacent pas un conseil juridique ou financier, mais elles évitent bien des détours.""",
     ["fintech", "startup", "entrepreneuriat"]),
    ("fr", "Santé & bien-être", "Mes règles simples pour mieux dormir",
     "Pas de recette miracle, juste de la régularité.",
     """Dormir mieux ne demande pas de matériel compliqué. Voici les règles qui ont le plus d'effet.

Se coucher et se lever à heures régulières, y compris le week-end. Le corps aime les repères.

Éloigner les écrans la dernière heure, et ranger le téléphone hors de portée du lit.

Garder la chambre fraîche, sombre et calme, et éviter la caféine en fin d'après-midi.

Si le sommeil ne vient pas, se lever quelques minutes et lire quelque chose de calme plutôt que de regarder l'heure.

Ces conseils sont généraux : en cas de difficultés persistantes, parlez-en à un professionnel de santé.""",
     ["sommeil", "bien-être", "habitudes"]),
    ("fr", "Livres & littérature", "Pourquoi relire un livre est (presque) toujours une bonne idée",
     "On ne lit jamais deux fois le même texte.",
     """Il y a des livres que l'on relit à intervalles réguliers, et chaque fois on y découvre autre chose.

Ce n'est pas le livre qui change, c'est nous : nos expériences, nos questions, notre humeur. Un roman lu à vingt ans ne raconte pas la même histoire à trente.

Relire permet aussi de remarquer ce qu'on avait manqué : une phrase, une structure, une idée glissée dans un chapitre.

Mon conseil : garder une courte liste de trois ou quatre livres « de chevet », et se donner le droit de les rouvrir sans culpabilité.""",
     ["lecture", "livres", "relecture"]),
    ("fr", "Tech & Startups", "Apprendre à programmer en autodidacte : ce qui aide vraiment",
     "Moins de tutoriels, plus de petits projets.",
     """Beaucoup d'autodidactes s'épuisent à enchaîner les tutoriels sans rien construire. Ce qui fait avancer, c'est de réaliser de petits projets.

Choisissez quelque chose d'utile pour vous : un suivi de dépenses, un carnet de lectures, un petit site pour un proche. Vous rencontrerez de vrais problèmes, et c'est là que l'on apprend.

Lisez le code des autres, posez des questions précises, et relisez ce que vous avez écrit quelques semaines plus tard.

Enfin, publiez votre travail, même imparfait. Un projet visible vaut mieux qu'un projet parfait caché dans un dossier.""",
     ["programmation", "apprentissage", "projets"]),
]
