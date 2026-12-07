package com.bestuzheff.foodcounter.data.backup

import androidx.room.withTransaction
import com.bestuzheff.foodcounter.data.local.BasicFoodSeeder
import com.bestuzheff.foodcounter.data.local.FoodCounterDatabase
import com.bestuzheff.foodcounter.data.repository.DiaryRepository
import com.bestuzheff.foodcounter.data.repository.ProductRepository
import com.bestuzheff.foodcounter.data.settings.SettingsRepository
import com.bestuzheff.foodcounter.domain.model.DiaryEntry
import com.bestuzheff.foodcounter.domain.model.Goals
import com.bestuzheff.foodcounter.domain.model.MealType
import com.bestuzheff.foodcounter.domain.model.Product
import com.bestuzheff.foodcounter.domain.model.ProductSource
import kotlinx.coroutines.flow.first
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import java.time.LocalDate
import java.time.OffsetDateTime
import javax.inject.Inject
import javax.inject.Singleton

@Serializable
data class BackupPayload(
    val version: Int = 1,
    val exportedAt: String = "",
    val goals: BackupGoals = BackupGoals(),
    val products: List<BackupProduct> = emptyList(),
    val entries: List<BackupEntry> = emptyList(),
)

@Serializable
data class BackupGoals(
    val kcal: Int? = null,
    val protein: Double? = null,
    val fat: Double? = null,
    val carbs: Double? = null,
)

@Serializable
data class BackupProduct(
    val id: Long = 0L,
    val barcode: String? = null,
    val name: String,
    val brand: String? = null,
    val kcal100: Double,
    val protein100: Double,
    val fat100: Double,
    val carbs100: Double,
    val source: String = "MANUAL",
    val userEdited: Boolean = false,
    val aiConfidence: Double? = null,
    val sourceUrl: String? = null,
    val imageUrl: String? = null,
    val createdAt: Long = 0L,
    val updatedAt: Long = 0L,
    val lastUsedAt: Long? = null,
)

@Serializable
data class BackupEntry(
    val id: Long = 0L,
    val dateEpochDay: Long,
    val mealType: String,
    val productId: Long? = null,
    val productName: String,
    val grams: Double,
    val kcal100: Double,
    val protein100: Double,
    val fat100: Double,
    val carbs100: Double,
    val createdAt: Long = 0L,
    val updatedAt: Long = 0L,
)

@Singleton
class BackupManager @Inject constructor(
    private val productRepository: ProductRepository,
    private val diaryRepository: DiaryRepository,
    private val settingsRepository: SettingsRepository,
    private val database: FoodCounterDatabase,
    private val basicFoodSeeder: BasicFoodSeeder,
    private val json: Json,
) {
    suspend fun exportJson(): String {
        val settings = settingsRepository.settings.first()
        val products = productRepository.getAll()
        val entries = diaryRepository.getAll()
        val payload = BackupPayload(
            version = 1,
            exportedAt = OffsetDateTime.now().toString(),
            goals = BackupGoals(
                kcal = settings.goals.kcal,
                protein = settings.goals.protein,
                fat = settings.goals.fat,
                carbs = settings.goals.carbs,
            ),
            products = products.map { it.toBackup() },
            entries = entries.map { it.toBackup() },
        )
        return json.encodeToString(BackupPayload.serializer(), payload)
    }

    suspend fun importJson(text: String): Result<Unit> = runCatching {
        val payload = json.decodeFromString(BackupPayload.serializer(), text)
        require(payload.version == 1) {
            "Неподдерживаемая версия файла: ${payload.version}. Ожидается версия 1."
        }
        val products = payload.products.map { it.toDomain() }
        val entries = payload.entries.map { it.toDomain() }
        validateProducts(products)
        validateEntries(entries)

        database.withTransaction {
            productRepository.replaceAll(products)
            diaryRepository.replaceAll(entries)
        }
        settingsRepository.setGoals(payload.goals.toGoals())
        basicFoodSeeder.seedIfNeeded()
    }

    private fun validateProducts(products: List<Product>) {
        products.forEach { product ->
            require(product.name.isNotBlank()) { "В файле есть продукт без названия." }
            require(product.kcal100 in 0.0..900.0) { "Некорректные калории у продукта «${product.name}»." }
            require(product.protein100 in 0.0..100.0) { "Некорректные белки у продукта «${product.name}»." }
            require(product.fat100 in 0.0..100.0) { "Некорректные жиры у продукта «${product.name}»." }
            require(product.carbs100 in 0.0..100.0) { "Некорректные углеводы у продукта «${product.name}»." }
        }
        val barcodes = products.mapNotNull { it.barcode }
        require(barcodes.size == barcodes.distinct().size) { "В файле есть продукты с одинаковым штрихкодом." }
    }

    private fun validateEntries(entries: List<DiaryEntry>) {
        entries.forEach { entry ->
            require(entry.grams > 0) { "Некорректное количество продукта «${entry.productName}»." }
            require(entry.kcal100 in 0.0..900.0) { "Некорректные калории в записи «${entry.productName}»." }
        }
    }

    private fun Product.toBackup(): BackupProduct = BackupProduct(
        id = id,
        barcode = barcode,
        name = name,
        brand = brand,
        kcal100 = kcal100,
        protein100 = protein100,
        fat100 = fat100,
        carbs100 = carbs100,
        source = source.name,
        userEdited = userEdited,
        aiConfidence = aiConfidence,
        sourceUrl = sourceUrl,
        imageUrl = imageUrl,
        createdAt = createdAt,
        updatedAt = updatedAt,
        lastUsedAt = lastUsedAt,
    )

    private fun BackupProduct.toDomain(): Product = Product(
        id = id,
        barcode = barcode,
        name = name,
        brand = brand,
        kcal100 = kcal100,
        protein100 = protein100,
        fat100 = fat100,
        carbs100 = carbs100,
        source = ProductSource.fromStorage(source),
        userEdited = userEdited,
        aiConfidence = aiConfidence,
        sourceUrl = sourceUrl,
        imageUrl = imageUrl,
        createdAt = createdAt,
        updatedAt = updatedAt,
        lastUsedAt = lastUsedAt,
    )

    private fun DiaryEntry.toBackup(): BackupEntry = BackupEntry(
        id = id,
        dateEpochDay = date.toEpochDay(),
        mealType = mealType.name,
        productId = productId,
        productName = productName,
        grams = grams,
        kcal100 = kcal100,
        protein100 = protein100,
        fat100 = fat100,
        carbs100 = carbs100,
        createdAt = createdAt,
        updatedAt = updatedAt,
    )

    private fun BackupEntry.toDomain(): DiaryEntry = DiaryEntry(
        id = id,
        date = LocalDate.ofEpochDay(dateEpochDay),
        mealType = MealType.fromStorage(mealType),
        productId = productId,
        productName = productName,
        grams = grams,
        kcal100 = kcal100,
        protein100 = protein100,
        fat100 = fat100,
        carbs100 = carbs100,
        createdAt = createdAt,
        updatedAt = updatedAt,
    )

    private fun BackupGoals.toGoals(): Goals = Goals(
        kcal = kcal,
        protein = protein,
        fat = fat,
        carbs = carbs,
    )
}
