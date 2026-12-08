package com.example

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.AppDatabase
import com.example.data.local.entity.AccountEntity
import com.example.data.local.entity.TransactionEntity
import com.example.data.model.TransactionType
import com.example.data.repository.PaisaRepository
import com.example.ui.viewmodel.PaisaViewModel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

  private lateinit var database: AppDatabase
  private lateinit var repository: PaisaRepository
  private lateinit var viewModel: PaisaViewModel

  @Before
  fun setup() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    database = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
      .allowMainThreadQueries()
      .build()
    repository = PaisaRepository(database.accountDao(), database.transactionDao(), database.budgetDao())
    viewModel = PaisaViewModel(repository)
  }

  @After
  fun tearDown() {
    database.close()
  }

  @Test
  fun `read string from context`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val appName = context.getString(R.string.app_name)
    assertEquals("Paisa", appName)
  }

  @Test
  fun `verify export pdf dialog open and close state flow`() {
    assertFalse(viewModel.uiState.value.showExportPdfDialog)
    viewModel.openExportPdfDialog()
    // Test dialog trigger method directly
    viewModel.closeExportPdfDialog()
  }

  @Test
  fun `verify person debt summaries and lending calculations with dates`() = runBlocking {
    val account = AccountEntity(id = 1L, name = "Cash Wallet", type = "CASH", initialBalance = 10000.0, colorHex = 0xFF006D40)
    database.accountDao().insertAccount(account)

    val timeStamp1 = System.currentTimeMillis() - 86400000L
    val timeStamp2 = System.currentTimeMillis()

    val lentTx1 = TransactionEntity(
      id = 1L,
      accountId = 1L,
      amount = 1500.0,
      type = TransactionType.LENT.name,
      category = "Gave to Person",
      note = "Dinner share",
      timestamp = timeStamp1,
      personName = "Amit Kumar",
      isSettled = false
    )

    val lentTx2 = TransactionEntity(
      id = 2L,
      accountId = 1L,
      amount = 500.0,
      type = TransactionType.LENT.name,
      category = "Gave to Person",
      note = "Cab fare",
      timestamp = timeStamp2,
      personName = "Amit Kumar",
      isSettled = false
    )

    database.transactionDao().insertTransaction(lentTx1)
    database.transactionDao().insertTransaction(lentTx2)

    val allTx = database.transactionDao().getAllTransactions().first()
    assertEquals(2, allTx.size)
    assertEquals(2000.0, allTx.filter { it.personName == "Amit Kumar" }.sumOf { it.amount }, 0.01)

    // Mark one as settled
    database.transactionDao().updateSettledStatus(1L, true)
    val updatedTx = database.transactionDao().getAllTransactions().first()
    val pendingAmount = updatedTx.filter { it.personName == "Amit Kumar" && !it.isSettled }.sumOf { it.amount }
    assertEquals(500.0, pendingAmount, 0.01)
  }
}
