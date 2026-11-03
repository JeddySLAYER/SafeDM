import React, { useCallback, useMemo, useState } from "react";
import {
  ActivityIndicator,
  Pressable,
  ScrollView,
  StyleSheet,
  Text,
  TextInput,
  View,
} from "react-native";
import { useFocusEffect } from "@react-navigation/native";
import { ApiError } from "../api/client";
import { listCategories } from "../api/guide";
import { IconBadge, IconGlyph } from "../components/Icons";
import Screen from "../components/Screen";
import ScreenHeader from "../components/ScreenHeader";
import { REFLEXES, SCENARIOS } from "../content/guideContent";
import { countChecked, getGuideProgress } from "../services/guideProgress";
import { colors, radii, shadow } from "../theme/tokens";

/**
 * Guide de bonnes pratiques.
 *
 * L'ecran n'est pas une table des matieres : il propose trois entrees —
 * les reflexes (a cocher), le quiz, et les situations — puis les articles
 * du CMS quand le serveur repond. Le tout marche hors ligne.
 */
export default function GuideScreen({ navigation }) {
  const [articles, setArticles] = useState([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState("");
  const [progress, setProgress] = useState({ checked: {} });
  const [query, setQuery] = useState("");

  const load = useCallback(async () => {
    setLoading(true);
    setError("");
    setProgress(await getGuideProgress());
    try {
      const data = await listCategories();
      const flat = (data || []).flatMap((cat) =>
        (cat.articles || []).map((article) => ({ ...article, category: cat.title })),
      );
      setArticles(flat);
    } catch (err) {
      if (err instanceof ApiError && err.status === 0) {
        setError("");
      } else {
        setError(
          err instanceof ApiError ? err.message : "Articles indisponibles.",
        );
      }
    } finally {
      setLoading(false);
    }
  }, []);

  useFocusEffect(
    useCallback(() => {
      let active = true;
      (async () => {
        await load();
        if (!active) return;
      })();
      return () => {
        active = false;
      };
    }, [load]),
  );

  const checkedCount = countChecked(progress);
  const reflexesPct = Math.round((checkedCount / REFLEXES.length) * 100);

  const filteredScenarios = useMemo(() => {
    const q = query.trim().toLowerCase();
    if (!q) return SCENARIOS;
    return SCENARIOS.filter(
      (s) =>
        s.title.toLowerCase().includes(q) ||
        s.tagline.toLowerCase().includes(q) ||
        s.situation?.toLowerCase().includes(q),
    );
  }, [query]);

  const filteredArticles = useMemo(() => {
    const q = query.trim().toLowerCase();
    if (!q) return articles;
    return articles.filter(
      (a) =>
        a.title?.toLowerCase().includes(q) ||
        a.category?.toLowerCase().includes(q),
    );
  }, [articles, query]);

  return (
    <Screen scroll>
      <ScreenHeader title="Guides & Réflexes Cyber" />
      <Text style={styles.subtitle}>
        Apprenez à repérer, analyser et réagir face aux arnaques. Des réflexes concrets pour rester serein au quotidien.
      </Text>

      <View style={styles.searchWrap}>
        <IconGlyph name="search" color={colors.textMuted} size={18} />
        <TextInput
          value={query}
          onChangeText={setQuery}
          placeholder="Rechercher un guide, un scénario..."
          placeholderTextColor={colors.textMuted}
          style={styles.searchInput}
          returnKeyType="search"
        />
        {query ? (
          <Pressable onPress={() => setQuery("")} hitSlop={10}>
            <IconGlyph name="close" color={colors.textMuted} size={18} />
          </Pressable>
        ) : null}
      </View>

      <Text style={styles.sectionEyebrow}>À l'essentiel</Text>
      <Text style={styles.sectionTitle}>Parcours prioritaire</Text>

      <Pressable
        style={styles.heroCard}
        onPress={() => navigation.navigate("GuideChecklist")}
        accessibilityRole="button"
      >
        <View style={styles.heroHeader}>
          <View style={styles.heroIcon}>
            <IconBadge name="shield" size={48} />
          </View>
          <View style={{ flex: 1 }}>
            <Text style={styles.heroTitle}>Les {REFLEXES.length} réflexes à maîtriser</Text>
            <Text style={styles.heroBody}>
              {checkedCount === 0
                ? "Faites le tour en 3 minutes pour avoir les bons automatismes."
                : checkedCount === REFLEXES.length
                  ? "Tous acquis. À réviser de temps à autre pour les garder frais."
                  : `${checkedCount}/${REFLEXES.length} acquis • ${reflexesPct}%`}
            </Text>
          </View>
          <IconGlyph name="chevron" color={colors.indigo600} size={22} />
        </View>
        <View style={styles.progressTrack}>
          <View style={[styles.progressFill, { width: `${reflexesPct}%` }]} />
        </View>
        <Text style={styles.heroCta}>Commencer / Reprendre le parcours</Text>
      </Pressable>

      <View style={styles.duoRow}>
        <Pressable
          style={[styles.duoCard, styles.duoCardPrimary]}
          onPress={() => navigation.navigate("GuideQuiz")}
          accessibilityRole="button"
        >
          <View style={styles.duoIcon}>
            <IconGlyph name="warning" color={colors.indigo700} size={20} />
          </View>
          <Text style={styles.duoTitle}>S'entraîner</Text>
          <Text style={styles.duoBody}>
            {progress.quizScore != null
              ? `Dernier score ${progress.quizScore}/${progress.quizTotal}`
              : "Mini-quiz interactif"}
          </Text>
        </Pressable>
        <Pressable
          style={styles.duoCard}
          onPress={() => navigation.navigate("GuideLesson", { scenarioId: SCENARIOS[0].id })}
          accessibilityRole="button"
        >
          <View style={styles.duoIconMuted}>
            <IconGlyph name="guide" color={colors.indigo600} size={20} />
          </View>
          <Text style={styles.duoTitle}>Scénario du jour</Text>
          <Text style={styles.duoBody}>Apprendre par un cas concret</Text>
        </Pressable>
      </View>

      <Text style={styles.sectionEyebrow}>Apprendre par situation</Text>
      <Text style={styles.sectionTitle}>Repérer & réagir</Text>
      {filteredScenarios.map((scenario, index) => (
        <Pressable
          key={scenario.id}
          style={({ pressed }) => [styles.scenarioCard, pressed && styles.pressedCard]}
          onPress={() =>
            navigation.navigate("GuideLesson", { scenarioId: scenario.id })
          }
          accessibilityRole="button"
        >
          <View style={styles.scenarioHeader}>
            <View style={styles.scenarioIconWrap}>
              <IconBadge name={scenario.icon} size={44} />
            </View>
            <View style={{ flex: 1 }}>
              <Text style={styles.scenarioKicker}>Scénario {index + 1}</Text>
              <Text style={styles.scenarioTitle}>{scenario.title}</Text>
              <Text style={styles.scenarioTagline}>{scenario.tagline}</Text>
            </View>
            <IconGlyph name="chevron" color={colors.indigo600} size={20} />
          </View>
          <View style={styles.scenarioFooter}>
            <Text style={styles.scenarioMeta}>Lire le parcours interactif</Text>
            <Text style={styles.scenarioMetaAccent}>~3 min</Text>
          </View>
        </Pressable>
      ))}

      {loading ? (
        <ActivityIndicator color={colors.indigo600} style={{ marginTop: 18 }} />
      ) : null}
      {error ? <Text style={styles.error}>{error}</Text> : null}

      {!loading && filteredArticles.length > 0 ? (
        <>
          <Text style={[styles.sectionEyebrow, { marginTop: 10 }]}>Compléments</Text>
          <Text style={styles.sectionTitle}>Pour aller plus loin</Text>
          {filteredArticles.map((article) => (
            <Pressable
              key={article.id}
              style={({ pressed }) => [styles.articleCard, pressed && styles.pressedCard]}
              onPress={() =>
                navigation.navigate("GuideArticle", { articleId: article.id })
              }
              accessibilityRole="button"
            >
              <View style={{ flex: 1 }}>
                {article.category ? (
                  <Text style={styles.articleCategory}>{article.category}</Text>
                ) : null}
                <Text style={styles.articleTitle}>{article.title}</Text>
                <Text style={styles.articleSubtitle}>Lecture fluide, paragraphe par paragraphe</Text>
              </View>
              <IconGlyph name="chevron" color={colors.indigo600} size={20} />
            </Pressable>
          ))}
        </>
      ) : null}

      {!loading && articles.length === 0 && !error && !query ? (
        <View style={styles.infoCard}>
          <IconGlyph name="guide" color={colors.indigo600} size={20} />
          <Text style={styles.infoText}>
            Les articles détaillés apparaissent quand le réseau est disponible. Le socle des réflexes et scénarios reste accessible hors ligne.
          </Text>
        </View>
      ) : null}

      {!loading && query && filteredScenarios.length === 0 && filteredArticles.length === 0 ? (
        <View style={styles.infoCard}>
          <Text style={styles.infoText}>Aucun résultat pour « {query} ». Essayez avec un autre mot-clé.</Text>
        </View>
      ) : null}
    </Screen>
  );
}

const styles = StyleSheet.create({
  subtitle: {
    fontSize: 15,
    color: colors.textTertiary,
    lineHeight: 24,
    marginBottom: 16,
  },
  searchWrap: {
    flexDirection: "row",
    alignItems: "center",
    gap: 10,
    backgroundColor: colors.surface,
    borderWidth: 1,
    borderColor: colors.borderSubtle,
    borderRadius: radii.xl,
    paddingHorizontal: 14,
    height: 48,
    marginBottom: 18,
    ...shadow.soft,
  },
  searchInput: {
    flex: 1,
    fontSize: 15,
    color: colors.textPrimary,
  },
  sectionEyebrow: {
    fontSize: 12,
    fontWeight: "800",
    color: colors.indigo600,
    textTransform: "uppercase",
    letterSpacing: 0.8,
    marginBottom: 4,
  },
  sectionTitle: {
    fontSize: 20,
    fontWeight: "800",
    color: colors.textPrimary,
    letterSpacing: -0.4,
    marginBottom: 12,
  },
  heroCard: {
    backgroundColor: colors.indigo50,
    borderRadius: radii["2xl"],
    padding: 18,
    marginBottom: 14,
    borderWidth: 1,
    borderColor: colors.indigo100,
    ...shadow.card,
  },
  heroHeader: {
    flexDirection: "row",
    alignItems: "center",
    gap: 14,
  },
  heroIcon: {
    width: 56,
    height: 56,
    borderRadius: radii.xl,
    alignItems: "center",
    justifyContent: "center",
    backgroundColor: colors.white,
    borderWidth: 1,
    borderColor: colors.indigo100,
  },
  heroTitle: {
    fontSize: 17,
    fontWeight: "800",
    color: colors.textPrimary,
    letterSpacing: -0.2,
  },
  heroBody: {
    fontSize: 13,
    color: colors.textTertiary,
    marginTop: 2,
    lineHeight: 19,
  },
  progressTrack: {
    height: 8,
    borderRadius: radii.pill,
    backgroundColor: colors.white,
    marginTop: 16,
    overflow: "hidden",
  },
  progressFill: {
    height: 8,
    borderRadius: radii.pill,
    backgroundColor: colors.indigo600,
  },
  heroCta: {
    marginTop: 10,
    fontSize: 13,
    fontWeight: "700",
    color: colors.indigo700,
  },
  duoRow: {
    flexDirection: "row",
    gap: 10,
    marginBottom: 22,
  },
  duoCard: {
    flex: 1,
    backgroundColor: colors.surface,
    borderWidth: 1,
    borderColor: colors.borderSubtle,
    borderRadius: radii.xl,
    padding: 16,
    ...shadow.soft,
  },
  duoCardPrimary: {
    backgroundColor: colors.indigo50,
    borderColor: colors.indigo100,
  },
  duoIcon: {
    width: 38,
    height: 38,
    borderRadius: radii.pill,
    alignItems: "center",
    justifyContent: "center",
    backgroundColor: colors.white,
    marginBottom: 10,
  },
  duoIconMuted: {
    width: 38,
    height: 38,
    borderRadius: radii.pill,
    alignItems: "center",
    justifyContent: "center",
    backgroundColor: colors.indigo50,
    marginBottom: 10,
  },
  duoTitle: {
    fontSize: 15,
    fontWeight: "800",
    color: colors.textPrimary,
    letterSpacing: -0.1,
  },
  duoBody: {
    fontSize: 12,
    color: colors.textTertiary,
    marginTop: 2,
  },
  scenarioCard: {
    backgroundColor: colors.surface,
    borderWidth: 1,
    borderColor: colors.borderSubtle,
    borderRadius: radii["2xl"],
    padding: 16,
    marginBottom: 12,
    ...shadow.soft,
  },
  pressedCard: {
    backgroundColor: colors.slate50,
  },
  scenarioHeader: {
    flexDirection: "row",
    alignItems: "center",
    gap: 12,
  },
  scenarioIconWrap: {
    width: 52,
    height: 52,
    borderRadius: radii.xl,
    alignItems: "center",
    justifyContent: "center",
    backgroundColor: colors.indigo50,
  },
  scenarioKicker: {
    fontSize: 11,
    fontWeight: "800",
    color: colors.indigo600,
    textTransform: "uppercase",
    letterSpacing: 0.6,
  },
  scenarioTitle: {
    fontSize: 16,
    fontWeight: "800",
    color: colors.textPrimary,
    marginTop: 2,
    letterSpacing: -0.2,
  },
  scenarioTagline: {
    fontSize: 13,
    color: colors.textTertiary,
    marginTop: 2,
    lineHeight: 19,
  },
  scenarioFooter: {
    flexDirection: "row",
    justifyContent: "space-between",
    marginTop: 12,
    paddingTop: 12,
    borderTopWidth: 1,
    borderTopColor: colors.borderSubtle,
  },
  scenarioMeta: {
    fontSize: 12,
    color: colors.textTertiary,
  },
  scenarioMetaAccent: {
    fontSize: 12,
    fontWeight: "700",
    color: colors.indigo600,
  },
  articleCard: {
    flexDirection: "row",
    alignItems: "center",
    gap: 12,
    backgroundColor: colors.surface,
    borderWidth: 1,
    borderColor: colors.borderSubtle,
    borderRadius: radii.xl,
    padding: 16,
    marginBottom: 10,
    ...shadow.soft,
  },
  articleCategory: {
    fontSize: 11,
    fontWeight: "800",
    color: colors.indigo600,
    textTransform: "uppercase",
    letterSpacing: 0.6,
    marginBottom: 2,
  },
  articleTitle: {
    fontSize: 15,
    fontWeight: "800",
    color: colors.textPrimary,
    letterSpacing: -0.1,
  },
  articleSubtitle: {
    fontSize: 12,
    color: colors.textTertiary,
    marginTop: 2,
  },
  error: { color: colors.danger, marginBottom: 12 },
  infoCard: {
    flexDirection: "row",
    alignItems: "flex-start",
    gap: 10,
    backgroundColor: colors.indigo50,
    borderRadius: radii.xl,
    padding: 14,
    borderWidth: 1,
    borderColor: colors.indigo100,
    marginTop: 6,
  },
  infoText: {
    flex: 1,
    fontSize: 13,
    color: colors.textTertiary,
    lineHeight: 19,
  },
});
