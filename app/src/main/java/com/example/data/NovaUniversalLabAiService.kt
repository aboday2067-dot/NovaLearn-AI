package com.example.data

import com.example.model.CodeSandboxResult
import com.example.model.ProgrammingLanguage
import com.example.model.UniversalScienceResult
import com.google.firebase.Firebase
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.generationConfig
import kotlinx.coroutines.withTimeout
import org.json.JSONObject

private const val LAB_TIMEOUT_MS = 60_000L

class NovaUniversalLabAiService {

    private val codeSchema = Schema.obj(
        properties = mapOf(
            "simulatedOutput" to Schema.string("Exact standard output / result of running the code"),
            "stepByStepTrace" to Schema.array(Schema.string(), "3-5 clear variable & execution state steps"),
            "timeComplexity" to Schema.string("Big-O time complexity e.g. O(n)"),
            "spaceComplexity" to Schema.string("Big-O space complexity e.g. O(1)"),
            "bugsOrImprovements" to Schema.string("Concise code quality feedback, edge-case bug check, or optimization tip"),
            "masteryScore" to Schema.integer("Code correctness & cleanliness score 0..100")
        )
    )

    private val codeModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.8-flash",
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = codeSchema
            }
        )
    }

    private val scienceSchema = Schema.obj(
        properties = mapOf(
            "discipline" to Schema.string("Exact scientific discipline (e.g., Quantum Mechanics, Organic Chemistry, Neuroscience, Astrophysics, Medicine, Economics)"),
            "experimentTitle" to Schema.string("Short crisp title for this realistic simulation"),
            "governingEquations" to Schema.string("Exact scientific equations, laws, or formal models governing the phenomenon"),
            "calculatedOutcome" to Schema.string("Realistic quantitative result with physical/scientific units"),
            "mechanismSteps" to Schema.array(Schema.string(), "3-5 causal step-by-step physical/biological/chemical stages"),
            "realWorldInsight" to Schema.string("Practical real-world engineering, clinical, or cosmic application"),
            "nextExperimentTip" to Schema.string("One concrete parameter variation the learner should test next"),
            "precisionScore" to Schema.integer("Scientific rigor and coherence score 0..100")
        )
    )

    private val scienceModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.8-flash",
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = scienceSchema
            }
        )
    }

    suspend fun runCodeSandbox(
        language: ProgrammingLanguage,
        sourceCode: String,
        customInput: String,
        isArabic: Boolean
    ): CodeSandboxResult {
        val langNote = if (isArabic) {
            "Keep simulatedOutput accurate to stdout, and write stepByStepTrace and bugsOrImprovements in clear Arabic."
        } else {
            "Keep simulatedOutput accurate to stdout, and write stepByStepTrace and bugsOrImprovements in clear English."
        }
        val prompt = """
            You are Nova Programming Lab & Realistic Execution Engine.
            Language: ${language.label}.
            Custom Stdin/Input: "${customInput.ifBlank { "(none)" }}".
            Source Code:
            ```${language.label}
            $sourceCode
            ```
            $langNote
            Execute the logic mentally with precision: show exact stdout (or compile/runtime error if broken), trace key variable iterations, state Time/Space Big-O, and give constructive feedback.
        """.trimIndent()

        val response = withTimeout(LAB_TIMEOUT_MS) {
            codeModel.generateContent(prompt)
        }
        val json = JSONObject(response.text ?: throw IllegalStateException("Empty code sandbox response"))
        val traceArr = json.optJSONArray("stepByStepTrace")
        val traces = if (traceArr == null) emptyList() else (0 until traceArr.length()).mapNotNull {
            traceArr.optString(it, "").trim().takeIf { s -> s.isNotEmpty() }
        }
        return CodeSandboxResult(
            language = language.label,
            simulatedOutput = json.optString("simulatedOutput", ""),
            stepByStepTrace = traces,
            timeComplexity = json.optString("timeComplexity", "O(n)"),
            spaceComplexity = json.optString("spaceComplexity", "O(1)"),
            bugsOrImprovements = json.optString("bugsOrImprovements", ""),
            masteryScore = json.optInt("masteryScore", 85).coerceIn(0, 100)
        )
    }

    suspend fun runUniversalScienceExperiment(
        disciplineHint: String,
        experimentIdea: String,
        parameters: String,
        isArabic: Boolean
    ): UniversalScienceResult {
        val langNote = if (isArabic) {
            "All text fields MUST be in accurate, inspiring Modern Standard Arabic (keep mathematical/SI symbols standard)."
        } else {
            "All text fields MUST be in accurate, inspiring English."
        }
        val prompt = """
            You are Nova Universal Science Simulator covering EVERY science in the universe (Physics, Quantum, Relativity, Chemistry, Medicine, Genetics, Neuroscience, Mathematics, Computer Science, Astronomy, Geology, Robotics, Economics, Climate Science).
            Requested Field: "$disciplineHint".
            Experiment / Phenomenon to Simulate: "$experimentIdea".
            Initial Conditions / Parameters: "${parameters.ifBlank { "Standard laboratory conditions" }}".
            $langNote
            Compute realistic, quantitatively accurate outcomes using real equations and units, trace the mechanism step-by-step, and inspire hands-on discovery.
        """.trimIndent()

        val response = withTimeout(LAB_TIMEOUT_MS) {
            scienceModel.generateContent(prompt)
        }
        val json = JSONObject(response.text ?: throw IllegalStateException("Empty science simulator response"))
        val stepsArr = json.optJSONArray("mechanismSteps")
        val steps = if (stepsArr == null) emptyList() else (0 until stepsArr.length()).mapNotNull {
            stepsArr.optString(it, "").trim().takeIf { s -> s.isNotEmpty() }
        }
        return UniversalScienceResult(
            discipline = json.optString("discipline", disciplineHint),
            experimentTitle = json.optString("experimentTitle", experimentIdea),
            governingEquations = json.optString("governingEquations", ""),
            calculatedOutcome = json.optString("calculatedOutcome", ""),
            mechanismSteps = steps,
            realWorldInsight = json.optString("realWorldInsight", ""),
            nextExperimentTip = json.optString("nextExperimentTip", ""),
            precisionScore = json.optInt("precisionScore", 90).coerceIn(0, 100)
        )
    }
}
