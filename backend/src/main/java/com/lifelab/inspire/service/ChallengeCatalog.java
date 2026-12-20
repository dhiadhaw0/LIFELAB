package com.lifelab.inspire.service;

import com.lifelab.inspire.model.IdeaArea;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.stereotype.Component;

/** Ready-made challenges with a small prompt for each day. Plain content kept in code: nothing here is personal data. */
@Component
public class ChallengeCatalog {

    public record Entry(String key, String title, String description, IdeaArea area, List<String> prompts) {
        public int totalDays() {
            return prompts.size();
        }
    }

    private static final List<Entry> ENTRIES = List.of(
            new Entry("write-7", "A week of writing", "Seven short prompts. A few lines each is plenty.", IdeaArea.WRITE, List.of(
                    "Describe the room you are in, as if to someone who cannot see it.",
                    "Write about a smell that takes you somewhere.",
                    "Write three sentences that begin with \"I used to think\".",
                    "Describe a stranger you noticed this week.",
                    "Write a short thank-you note you may never send.",
                    "Rewrite an everyday moment as if it were the opening of a novel.",
                    "Write about what you would tell yourself a year ago.")),
            new Entry("make-7", "A week of making", "Make one small thing a day. It does not need to be good, only made.", IdeaArea.CREATE, List.of(
                    "Sketch an object on your desk in five minutes.",
                    "Fix or improve something small at home.",
                    "Make something from materials you were about to throw away.",
                    "Cook one dish you have never made.",
                    "Make a tiny gift for someone.",
                    "Redo something you made earlier this week, differently.",
                    "Show someone what you made this week.")),
            new Entry("wander-7", "A week of wandering", "See your own surroundings as a traveller would.", IdeaArea.EXPLORE, List.of(
                    "Walk a street you have never walked.",
                    "Enter a shop or a place you normally pass.",
                    "Take a photograph of something nobody else would notice.",
                    "Eat or drink somewhere new.",
                    "Find the highest or quietest place near you.",
                    "Talk to someone local about their favourite spot.",
                    "Plan a small trip you would like to take next.")),
            new Entry("curious-7", "A week of curiosity", "One question a day, followed for a few minutes.", IdeaArea.READ, List.of(
                    "Look up something you pretended to understand.",
                    "Read the first chapter of a book you would not normally pick.",
                    "Learn five words in another language.",
                    "Watch or read about how something everyday is made.",
                    "Ask someone what they are reading or learning.",
                    "Read an article that disagrees with you, and find its best point.",
                    "Write down three questions you want to follow next.")),
            new Entry("kind-7", "A week of small kindnesses", "Looking after yourself and others, a little at a time.", IdeaArea.GROW, List.of(
                    "Do one thing today only because it makes you feel good.",
                    "Message someone you have been meaning to.",
                    "Go to bed half an hour earlier.",
                    "Write down three things that went well.",
                    "Do a small favour without being asked.",
                    "Spend ten minutes outside with no phone.",
                    "Forgive yourself for something small.")));

    private static final Map<String, Entry> BY_KEY = ENTRIES.stream().collect(Collectors.toMap(Entry::key, Function.identity()));

    public List<Entry> all() {
        return ENTRIES;
    }

    public Optional<Entry> find(String key) {
        return key == null ? Optional.empty() : Optional.ofNullable(BY_KEY.get(key));
    }
}
