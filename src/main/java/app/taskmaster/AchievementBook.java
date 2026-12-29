package app.taskmaster;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.BiConsumer;
import java.util.function.IntUnaryOperator;
import net.runelite.api.Quest;
import net.runelite.api.Skill;

/**
 * Read-only diary hints. A packed task flag can remove a prerequisite from a
 * hint, but only the game's regional completion flag awards a diary.
 */
final class AchievementBook
{
    private static final AchievementBook BOOK = new AchievementBook();
    private final Map<String, List<Step>> byDiary = new HashMap<>();
    private final Map<Integer, String> sources = new LinkedHashMap<>();

    private AchievementBook()
    {
        AchievementData.populate(this);
    }

    static final class Guidance
    {
        final Set<Quest> quests = EnumSet.noneOf(Quest.class);
        final Map<Skill, Integer> levels = new EnumMap<>(Skill.class);
        final List<String> other = new ArrayList<>();
        boolean cape;
        boolean wilderness;

        String detail()
        {
            List<String> notes = new ArrayList<>();
            if (cape)
            {
                notes.add("Finish all quests and perform the quest cape emote in the Wise Old Man's house.");
            }
            if (wilderness) notes.add("Includes a trip into the Wilderness. You may lose items.");
            List<String> preparation = new ArrayList<>();
            for (Quest quest : quests) preparation.add(quest.getName());
            preparation.addAll(other);
            levels.forEach((skill, level) -> preparation.add(skill.getName() + " " + level));
            if (!preparation.isEmpty())
            {
                notes.add("Plan for " + String.join(", ", preparation) + ".");
            }
            notes.add("Check the Achievement Diary for the remaining steps.");
            return String.join(" ", notes);
        }
    }

    static final class Step
    {
        final String key;
        final int shift;
        final boolean counter;
        final List<BiConsumer<Snapshot, Guidance>> hints = new ArrayList<>();

        private Step(String key, int shift, boolean counter)
        {
            this.key = key;
            this.shift = shift;
            this.counter = counter;
        }

        void includeIfMissing(Snapshot s, Guidance guide)
        {
            Integer raw = s.totals.get(key);
            if (raw != null && (counter ? raw > shift : ((raw >>> shift) & 1) != 0)) return;
            for (BiConsumer<Snapshot, Guidance> hint : hints) hint.accept(s, guide);
        }

        Step level(Skill skill, int target)
        {
            hints.add((s, g) -> {
                if (s.level(skill) < target) g.levels.merge(skill, target, Math::max);
            });
            return this;
        }

        Step after(Quest quest)
        {
            hints.add((s, g) -> {
                if (!s.done(quest)) g.quests.add(quest);
            });
            return this;
        }

        Step minimum(String key, int target, String label)
        {
            hints.add((s, g) -> {
                if (s.value(key) < target && !g.other.contains(label)) g.other.add(label);
            });
            return this;
        }

        Step note(String note)
        {
            hints.add((s, g) -> {
                if (!g.other.contains(note)) g.other.add(note);
            });
            return this;
        }

        Step cape()
        {
            hints.add((s, g) -> g.cape = true);
            return this;
        }

        Step wilderness()
        {
            hints.add((s, g) -> g.wilderness = true);
            return this;
        }
    }

    Step diary(String diary, int varp, int shift)
    {
        return step(diary, varp, shift);
    }

    Step counter(String diary, int varbit, int threshold)
    {
        return step(diary, ~varbit, threshold);
    }

    private Step step(String diary, int source, int shift)
    {
        // Negative keys distinguish Karamja varbits from packed diary varps.
        String key = sources.computeIfAbsent(source, id -> "diary:word:" + id);
        Step step = new Step(key, shift, source < 0);
        byDiary.computeIfAbsent("diary:" + diary, ignored -> new ArrayList<>()).add(step);
        return step;
    }

    static boolean readCounters(IntUnaryOperator bits, IntUnaryOperator vars, Snapshot s)
    {
        boolean changed = false;
        for (Map.Entry<Integer, String> entry : BOOK.sources.entrySet())
        {
            int id = entry.getKey();
            int raw = id < 0 ? bits.applyAsInt(~id) : vars.applyAsInt(id);
            Integer old = s.totals.put(entry.getValue(), raw);
            changed |= old == null || old != raw;
        }
        return changed;
    }

    static Guidance guidance(Snapshot s, String diary)
    {
        Guidance result = new Guidance();
        for (Step step : BOOK.byDiary.getOrDefault(diary, List.of()))
        {
            step.includeIfMissing(s, result);
        }
        return result;
    }
}
