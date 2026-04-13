package com.yourname.nicee.presentation.farm

import android.app.AlertDialog
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ProgressBar
import android.widget.TextView
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.fragment.app.setFragmentResultListener
import androidx.navigation.fragment.findNavController
import androidx.recyclerview.widget.GridLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.airbnb.lottie.LottieAnimationView
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.SetOptions
import com.yourname.nicee.R
import com.yourname.nicee.data.model.FlowerPlot
import com.yourname.nicee.data.model.AnimalInstance
import com.yourname.nicee.data.repository.FirebaseRepository
import kotlin.math.pow

class FarmFragment : Fragment() {

    private val db = FirebaseFirestore.getInstance()
    private val auth = FirebaseAuth.getInstance()
    private val repository = FirebaseRepository()

    private lateinit var flowerAdapter: FlowerAdapter

    private var tvGoldBalance: TextView? = null
    private var tvExpValue: TextView? = null
    private var pbExp: ProgressBar? = null
    private var tvLevel: TextView? = null
    private var tvStreakValue: TextView? = null

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View? {
        return inflater.inflate(R.layout.fragment_farm, container, false)
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        tvGoldBalance = view.findViewById(R.id.tvGoldBalance)
        tvExpValue = view.findViewById(R.id.tvExpValue)
        pbExp = view.findViewById(R.id.pbExp)
        tvLevel = view.findViewById(R.id.tvLevel)
        tvStreakValue = view.findViewById(R.id.tvStreakValue)

        setupFlowerGarden(view)

        view.findViewById<View>(R.id.btnOpenInventory)?.setOnClickListener {
            findNavController().navigate(R.id.action_farmFragment_to_inventoryFragment)
        }

        val userId = auth.currentUser?.uid ?: return

        listenToUserProfile(userId)
        loadFlowersFromFirebase(userId)
        loadAllAnimalsFromFirebase(view, userId)

        setFragmentResultListener("INVENTORY_REQUEST") { _, bundle ->
            val itemName = bundle.getString("ITEM_NAME") ?: ""
            val jsonName = bundle.getString("ITEM_IMAGE") ?: ""
            val itemId = bundle.getString("ITEM_ID") ?: ""
            val itemType = bundle.getString("ITEM_TYPE") ?: ""

            if (itemType == "SEED" || itemName.contains("Hạt")) {
                handlePlantFlower(itemName, jsonName, itemId)
            } else {
                handleSpawnLottieAnimal(itemName, jsonName, itemId)
            }
        }
    }

    // ======================== STATUS BAR ========================

    private fun listenToUserProfile(userId: String) {
        db.collection("users").document(userId).addSnapshotListener { snapshot, _ ->
            if (snapshot != null && snapshot.exists()) {
                val gold = snapshot.getLong("gold") ?: 0L
                val xp = snapshot.getLong("xp") ?: 0L
                val level = snapshot.getLong("level") ?: 1L
                val streak = snapshot.getLong("streak") ?: 0L

                val maxXp = (1000.0 * 1.5.pow((level - 1).toDouble())).toLong()

                tvGoldBalance?.text = String.format("%,d", gold)
                tvLevel?.text = "Lv.$level"
                tvExpValue?.text = "$xp / $maxXp"
                tvStreakValue?.text = streak.toString()

                pbExp?.max = 100
                if (maxXp > 0) {
                    pbExp?.progress = ((xp.toDouble() / maxXp.toDouble()) * 100).toInt()
                }
            }
        }
    }

    // ======================== QUẢN LÝ VƯỜN HOA ========================

    private fun setupFlowerGarden(view: View) {
        flowerAdapter = FlowerAdapter { clickedFlower ->
            AlertDialog.Builder(context).setTitle("Thu hoạch").setMessage("Thu hoạch hoa này để nhận 5 Vàng?")
                .setPositiveButton("Đồng ý") { _, _ -> processHarvest(clickedFlower.slotIndex, isFlower = true) }
                .setNegativeButton("Hủy", null).show()
        }
        val rv = view.findViewById<RecyclerView>(R.id.rvFlowerSlots)
        rv.layoutManager = GridLayoutManager(context, 4)
        rv.adapter = flowerAdapter
    }

    private fun loadFlowersFromFirebase(userId: String) {
        db.collection("users").document(userId).collection("flower_plots")
            .addSnapshotListener { snapshot, _ ->
                val list = snapshot?.mapNotNull { it.toObject(FlowerPlot::class.java) } ?: emptyList()
                flowerAdapter.updateData(list)
            }
    }

    private fun handlePlantFlower(name: String, imageRes: String, itemId: String) {
        val userId = auth.currentUser?.uid ?: return
        val flowerRef = db.collection("users").document(userId).collection("flower_plots")

        flowerRef.get().addOnSuccessListener { snapshot ->
            val occupied = snapshot.documents.mapNotNull {
                if (it.getBoolean("isOccupied") == true) it.getLong("slotIndex")?.toInt() else null
            }
            val targetSlot = (0..7).firstOrNull { it !in occupied }

            if (targetSlot != null) {
                val duration = if (name.contains("Hướng Dương")) 60000L else 30000L

                // ĐÃ SỬA LỖI TRUYỀN THAM SỐ: Sử dụng Named Arguments
                val newFlower = FlowerPlot(
                    slotIndex = targetSlot,
                    flowerName = name,
                    imageResName = imageRes,
                    isNeedsWater = false,
                    isOccupied = true,
                    plantedTime = System.currentTimeMillis(),
                    growDuration = duration
                )

                flowerRef.document(targetSlot.toString()).set(newFlower)
                repository.useItem(userId, itemId) { if (it) Toast.makeText(context, "Đã gieo hạt!", Toast.LENGTH_SHORT).show() }
            } else {
                Toast.makeText(context, "Vườn hoa đã đầy!", Toast.LENGTH_SHORT).show()
            }
        }
    }

    // ======================== QUẢN LÝ CHUỒNG THÚ ========================

    private fun loadAllAnimalsFromFirebase(rootView: View, userId: String) {
        val plots = listOf("plot_sheep", "plot_cow", "plot_chicken", "plot_pig")
        plots.forEach { docName ->
            val layoutId = getPlotIdByDoc(docName)
            db.collection("users").document(userId).collection("farm_metadata").document(docName)
                .collection("instances").addSnapshotListener { snapshot, _ ->
                    resetAnimalViews(rootView, layoutId)
                    snapshot?.documents?.forEachIndexed { index, doc ->
                        val animal = doc.toObject(AnimalInstance::class.java)
                        if (animal != null && index < 4) {
                            showLottieAtSlot(rootView, layoutId, index, animal, docName)
                        }
                    }
                }
        }
    }

    private fun resetAnimalViews(rootView: View, plotLayoutId: Int) {
        val group = rootView.findViewById<ViewGroup>(plotLayoutId)?.findViewById<ViewGroup>(R.id.groupAnimals)
        for (i in 1..4) {
            val id = resources.getIdentifier("animal$i", "id", context?.packageName)
            group?.findViewById<View>(id)?.visibility = View.GONE
        }
    }

    private fun showLottieAtSlot(rootView: View, plotLayoutId: Int, index: Int, animal: AnimalInstance, docName: String) {
        val group = rootView.findViewById<ViewGroup>(plotLayoutId)?.findViewById<ViewGroup>(R.id.groupAnimals)
        val viewId = resources.getIdentifier("animal${index+1}", "id", context?.packageName)
        val lottieView = group?.findViewById<LottieAnimationView>(viewId)

        lottieView?.apply {
            val resId = resources.getIdentifier(animal.imageRes, "raw", context?.packageName)
            if (resId != 0) {
                setAnimation(resId)
                visibility = View.VISIBLE
                val isReady = System.currentTimeMillis() >= (animal.spawnTime + animal.produceDuration)
                alpha = if (isReady) 1.0f else 0.5f
                if (isReady) playAnimation() else pauseAnimation()

                // Nhấn vào thú
                setOnClickListener { showAnimalActionDialog(docName, animal) }
            }
        }
    }

    private fun handleSpawnLottieAnimal(name: String, jsonName: String, itemId: String) {
        val userId = auth.currentUser?.uid ?: return
        val docName = getDocName(name)
        val plotRef = db.collection("users").document(userId).collection("farm_metadata").document(docName)

        plotRef.collection("instances").get().addOnSuccessListener { snapshot ->
            if (snapshot.size() < 4) {
                val duration = when {
                    name.contains("Bò") -> 300000L // 5 phút
                    name.contains("Gà") -> 120000L // 2 phút
                    else -> 60000L
                }
                val instanceId = "id_${System.currentTimeMillis()}"
                val animal = AnimalInstance(instanceId, name, jsonName, System.currentTimeMillis(), duration)
                plotRef.collection("instances").document(instanceId).set(animal)
                repository.useItem(userId, itemId) { if (it) Toast.makeText(context, "Đã thả thú!", Toast.LENGTH_SHORT).show() }
            } else {
                Toast.makeText(context, "Chuồng đã đầy!", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun showAnimalActionDialog(docName: String, animal: AnimalInstance) {
        val isReady = System.currentTimeMillis() >= (animal.spawnTime + animal.produceDuration)
        val builder = AlertDialog.Builder(context).setTitle(animal.name)

        if (isReady) {
            builder.setMessage("Sẵn sàng thu hoạch sản phẩm!")
            builder.setPositiveButton("Thu hoạch (+10 Vàng)") { _, _ ->
                processHarvest(0, isFlower = false, docName = docName, animalId = animal.id)
            }
        } else {
            val remaining = (animal.spawnTime + animal.produceDuration - System.currentTimeMillis()) / 1000
            builder.setMessage("Đang sản xuất... (Còn ${remaining}s)")
        }

        builder.setNeutralButton("Bán thú (+50 Vàng)") { _, _ -> processSellAnimal(docName, animal.id) }
        builder.setNegativeButton("Đóng", null).show()
    }

    // ======================== GIAO DỊCH KINH TẾ (TRANSACTION) ========================

    private fun processHarvest(slotIndex: Int, isFlower: Boolean, docName: String = "", animalId: String = "") {
        val userId = auth.currentUser?.uid ?: return
        val userRef = db.collection("users").document(userId)

        db.runTransaction { transaction ->
            // 1. Đọc dữ liệu user trước tiên
            val userSnap = transaction.get(userRef)
            var gold = userSnap.getLong("gold") ?: 0L
            var xp = userSnap.getLong("xp") ?: 0L
            var level = userSnap.getLong("level") ?: 1L

            // 2. Cập nhật hoa hoặc thú
            if (isFlower) {
                val flowerRef = userRef.collection("flower_plots").document(slotIndex.toString())
                transaction.delete(flowerRef) // Xóa hoa
                gold += 5
                xp += 500
            } else {
                val animalRef = userRef.collection("farm_metadata").document(docName).collection("instances").document(animalId)
                transaction.update(animalRef, "spawnTime", System.currentTimeMillis()) // Reset thời gian cho thú
                gold += 10
                xp += 1000
            }

            // 3. Xử lý cấp độ (Vòng lặp chống nhảy vọt)
            var maxXp = (1000.0 * 1.5.pow((level - 1).toDouble())).toLong()
            var leveledUp = false
            while (xp >= maxXp) {
                xp -= maxXp
                level += 1
                leveledUp = true
                maxXp = (1000.0 * 1.5.pow((level - 1).toDouble())).toLong()
            }

            // 4. Lưu lại dữ liệu user
            transaction.set(userRef, mapOf("gold" to gold, "xp" to xp, "level" to level), SetOptions.merge())
            leveledUp
        }.addOnSuccessListener { leveledUp ->
            if (leveledUp) Toast.makeText(context, "🎉 BẠN ĐÃ THĂNG CẤP! 🎉", Toast.LENGTH_SHORT).show()
            else Toast.makeText(context, "Thu hoạch thành công!", Toast.LENGTH_SHORT).show()
        }
    }

    private fun processSellAnimal(docName: String, animalId: String) {
        val userId = auth.currentUser?.uid ?: return
        val userRef = db.collection("users").document(userId)

        db.runTransaction { transaction ->
            val gold = (transaction.get(userRef).getLong("gold") ?: 0L) + 50 // Bán thú được 50 Vàng
            val animalRef = userRef.collection("farm_metadata").document(docName).collection("instances").document(animalId)
            transaction.delete(animalRef) // Xóa hẳn con thú
            transaction.set(userRef, mapOf("gold" to gold), SetOptions.merge())
            null
        }.addOnSuccessListener { Toast.makeText(context, "Đã bán thú lấy 50 Vàng!", Toast.LENGTH_SHORT).show() }
    }

    // --- Các hàm hỗ trợ Mapping định danh ---
    private fun getPlotId(name: String) = when {
        name.contains("Cừu") -> R.id.plotSheep
        name.contains("Bò") -> R.id.plotCow
        name.contains("Gà") -> R.id.plotChicken
        name.contains("Heo") -> R.id.plotPig
        else -> R.id.plotSheep
    }

    private fun getDocName(name: String) = when {
        name.contains("Cừu") -> "plot_sheep"
        name.contains("Bò") -> "plot_cow"
        name.contains("Gà") -> "plot_chicken"
        name.contains("Heo") -> "plot_pig"
        else -> "plot_sheep"
    }

    private fun getPlotIdByDoc(docId: String) = when (docId) {
        "plot_sheep" -> R.id.plotSheep
        "plot_cow" -> R.id.plotCow
        "plot_chicken" -> R.id.plotChicken
        "plot_pig" -> R.id.plotPig
        else -> R.id.plotSheep
    }
}