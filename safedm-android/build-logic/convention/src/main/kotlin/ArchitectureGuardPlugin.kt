import org.gradle.api.DefaultTask
import org.gradle.api.GradleException
import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.api.artifacts.ProjectDependency
import org.gradle.api.file.ConfigurableFileCollection
import org.gradle.api.file.DirectoryProperty
import org.gradle.api.tasks.Internal
import org.gradle.api.provider.MapProperty
import org.gradle.api.tasks.Input
import org.gradle.api.tasks.InputFiles
import org.gradle.api.tasks.PathSensitive
import org.gradle.api.tasks.PathSensitivity
import org.gradle.api.tasks.TaskAction

/**
 * Garde-fous d'architecture (docs/ANDROID_MIGRATION_PLAN.md §2.2 et §8), appliqué au projet racine.
 *
 * - `checkModuleGraph` : règles de dépendance entre modules.
 * - `checkDesignTokens` : aucune couleur en dur hors de `core:designsystem`.
 * - `checkArchitecture` : les deux, branché sur `check`.
 */
class ArchitectureGuardPlugin : Plugin<Project> {
    override fun apply(target: Project) = with(target) {
        require(this == rootProject) { "safedm.architecture.guard s'applique au projet racine" }

        val graph = tasks.register("checkModuleGraph", CheckModuleGraphTask::class.java) {
            group = "verification"
            description = "Vérifie les règles de dépendance entre modules."
        }
        gradle.projectsEvaluated {
            val edges = mutableMapOf<String, List<String>>()
            subprojects.forEach { p ->
                val deps = p.configurations
                    .filter { it.name in DECLARED_CONFIGURATIONS || it.name.endsWith("Implementation") || it.name.endsWith("Api") }
                    .flatMap { c -> c.dependencies.withType(ProjectDependency::class.java).map { it.path } }
                    .filter { it != p.path }
                    .distinct()
                edges[p.path] = deps
            }
            graph.configure { this.edges.set(edges) }
        }

        val tokens = tasks.register("checkDesignTokens", CheckDesignTokensTask::class.java) {
            group = "verification"
            description = "Interdit Color(0x…) en dehors de core:designsystem."
            root.set(rootDir)
            sources.from(
                fileTree(rootDir) {
                    include("**/src/main/**/*.kt")
                    exclude("core/designsystem/**", "build-logic/**", "**/build/**")
                },
            )
        }

        tasks.register("checkArchitecture") {
            group = "verification"
            description = "Toutes les règles d'architecture SafeDM."
            dependsOn(graph, tokens)
        }
        subprojects { pluginManager.withPlugin("base") { tasks.named("check") { dependsOn(rootProject.tasks.named("checkArchitecture")) } } }
    }

    private companion object {
        val DECLARED_CONFIGURATIONS = setOf("api", "implementation", "compileOnly", "runtimeOnly")
    }
}

abstract class CheckModuleGraphTask : DefaultTask() {
    @get:Input
    abstract val edges: MapProperty<String, List<String>>

    @TaskAction
    fun check() {
        val violations = edges.get().flatMap { (from, tos) -> tos.mapNotNull { to -> violation(from, to) } }
        if (violations.isNotEmpty()) {
            throw GradleException("Règles d'architecture violées :\n" + violations.joinToString("\n") { "  • $it" })
        }
        logger.lifecycle("Graphe de modules conforme (${edges.get().size} modules).")
    }

    private fun violation(from: String, to: String): String? = when {
        from.startsWith(":feature:") && to.startsWith(":feature:") ->
            "$from → $to : une feature ne dépend jamais d'une autre feature (passer par la navigation)."
        from.startsWith(":feature:") && to in DATA_LAYER ->
            "$from → $to : une feature passe par core:domain, jamais par la couche de données."
        from.startsWith(":engine:") && (to == ":core:network" || to == ":core:data" || to == ":core:database") ->
            "$from → $to : le moteur n'a ni réseau ni stockage (le texte des messages ne doit pas en sortir)."
        from.startsWith(":engine:") && from != ":engine:api" && to.startsWith(":engine:") && to != ":engine:api" ->
            "$from → $to : les briques du moteur ne communiquent que via engine:api."
        from == ":core:designsystem" && to != ":core:designsystem" ->
            "$from → $to : le design system ne dépend de rien du domaine."
        (from == ":core:model" || from == ":engine:api") && !to.startsWith(":core:model") ->
            "$from → $to : les modèles purs n'ont pas de dépendance interne."
        !from.startsWith(":app") && to.startsWith(":app") -> "$from → $to : rien ne dépend de :app."
        else -> null
    }

    private companion object {
        val DATA_LAYER = setOf(":core:data", ":core:database", ":core:datastore", ":core:network", ":core:security")
    }
}

abstract class CheckDesignTokensTask : DefaultTask() {
    @get:InputFiles
    @get:PathSensitive(PathSensitivity.RELATIVE)
    abstract val sources: ConfigurableFileCollection

    @get:Internal
    abstract val root: DirectoryProperty

    @TaskAction
    fun check() {
        val rawColor = Regex("""\bColor\(\s*0x[0-9A-Fa-f]+""")
        val hits = sources.files.flatMap { f ->
            f.readLines().mapIndexedNotNull { i, line ->
                if (rawColor.containsMatchIn(line)) "${f.relativeTo(root.get().asFile)}:${i + 1}" else null
            }
        }
        if (hits.isNotEmpty()) {
            throw GradleException(
                "Couleurs en dur interdites hors de core:designsystem (utiliser SafeDmTheme.colors) :\n" +
                    hits.joinToString("\n") { "  • $it" },
            )
        }
    }
}
