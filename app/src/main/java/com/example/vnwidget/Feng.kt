package com.example.vnwidget

/** Các phép tính phong thủy cơ bản (theo cách tính dân gian, mang tính tham khảo). */
object Feng {
    val CUNG = arrayOf("", "Khảm", "Khôn", "Chấn", "Tốn", "", "Càn", "Đoài", "Cấn", "Ly")
    private val CUNG_HANH = arrayOf("", "Thủy", "Thổ", "Mộc", "Mộc", "", "Kim", "Kim", "Thổ", "Hỏa")

    /** Thứ tự: Sinh Khí, Thiên Y, Diên Niên, Phục Vị | Tuyệt Mệnh, Ngũ Quỷ, Lục Sát, Họa Hại. */
    private val HUONG: Array<Array<String>> = arrayOf(
        emptyArray<String>(),
        arrayOf("Đông Nam", "Đông", "Nam", "Bắc", "Tây Nam", "Đông Bắc", "Tây Bắc", "Tây"),
        arrayOf("Đông Bắc", "Tây", "Tây Bắc", "Tây Nam", "Bắc", "Đông", "Nam", "Đông Nam"),
        arrayOf("Nam", "Bắc", "Đông Nam", "Đông", "Tây", "Tây Bắc", "Đông Bắc", "Tây Nam"),
        arrayOf("Bắc", "Nam", "Đông", "Đông Nam", "Đông Bắc", "Tây Nam", "Tây", "Tây Bắc"),
        emptyArray<String>(),
        arrayOf("Tây", "Đông Bắc", "Tây Nam", "Tây Bắc", "Nam", "Đông Nam", "Bắc", "Đông"),
        arrayOf("Tây Bắc", "Tây Nam", "Đông Bắc", "Tây", "Đông", "Nam", "Đông Nam", "Bắc"),
        arrayOf("Tây Nam", "Tây Bắc", "Tây", "Đông Bắc", "Đông Nam", "Bắc", "Đông", "Nam"),
        arrayOf("Đông", "Đông Nam", "Bắc", "Nam", "Tây Bắc", "Tây", "Tây Nam", "Đông Bắc")
    )

    fun tuoiMu(birth: Int, year: Int): Int = year - birth + 1

    fun kimLau(tm: Int): String? = when (tm % 9) {
        1 -> "Kim Lâu Thân (ảnh hưởng bản thân gia chủ)"
        3 -> "Kim Lâu Thê (ảnh hưởng vợ/chồng)"
        6 -> "Kim Lâu Tử (ảnh hưởng con cái)"
        8 -> "Kim Lâu Súc (ảnh hưởng vật nuôi, gia súc)"
        else -> null
    }

    /** (tên, tốt?) */
    fun hoangOc(tm: Int): Pair<String, Boolean> = when (tm % 6) {
        1 -> Pair("Nhất Kiết (tốt)", true)
        2 -> Pair("Nhì Nghi (tốt)", true)
        3 -> Pair("Tam Địa Sát (xấu)", false)
        4 -> Pair("Tứ Tấn Tài (tốt)", true)
        5 -> Pair("Ngũ Thọ Tử (xấu)", false)
        else -> Pair("Lục Hoang Ốc (xấu)", false)
    }

    /** 0 = không phạm; 1..3 = đang ở năm thứ mấy của Tam Tai. */
    fun tamTai(birth: Int, year: Int): Int {
        val bc = (birth + 8) % 12
        val list = when (bc) {
            8, 0, 4 -> listOf(2, 3, 4)
            5, 9, 1 -> listOf(11, 0, 1)
            2, 6, 10 -> listOf(8, 9, 10)
            else -> listOf(5, 6, 7)
        }
        val i = list.indexOf((year + 8) % 12)
        return if (i < 0) 0 else i + 1
    }

    fun cungPhi(birth: Int, male: Boolean): Int {
        var d = (birth / 10 % 10) + (birth % 10)
        while (d > 9) d = d / 10 + d % 10
        var k = if (birth < 2000) (if (male) 11 - d else 4 + d) else (if (male) 9 - d else 6 + d)
        while (k > 9) k -= 9
        while (k <= 0) k += 9
        if (k == 5) k = if (male) 2 else 8
        return k
    }

    fun cungHanh(k: Int): String = CUNG_HANH[k]
    fun nhom(k: Int): String = if (k == 1 || k == 3 || k == 4 || k == 9) "Đông tứ mệnh" else "Tây tứ mệnh"
    fun huong(k: Int): Array<String> = HUONG[k]

    fun hanhOf(napAm: String): String = napAm.trim().split(" ").last()

    class Menh(val mau: String, val mauSinh: String, val mauKhac: String, val so: String, val huong: String)

    fun menh(hanh: String): Menh = when (hanh) {
        "Kim" -> Menh("Trắng, xám, ánh kim", "Vàng, nâu (Thổ sinh Kim)", "Đỏ, cam, hồng, tím (Hỏa khắc Kim)", "4 và 9", "Tây, Tây Bắc")
        "Mộc" -> Menh("Xanh lá", "Đen, xanh dương (Thủy sinh Mộc)", "Trắng, xám (Kim khắc Mộc)", "3 và 8", "Đông, Đông Nam")
        "Thủy" -> Menh("Đen, xanh dương", "Trắng, xám (Kim sinh Thủy)", "Vàng, nâu (Thổ khắc Thủy)", "1 và 6", "Bắc")
        "Hỏa" -> Menh("Đỏ, cam, hồng, tím", "Xanh lá (Mộc sinh Hỏa)", "Đen, xanh dương (Thủy khắc Hỏa)", "2 và 7", "Nam")
        else -> Menh("Vàng, nâu", "Đỏ, cam, hồng, tím (Hỏa sinh Thổ)", "Xanh lá (Mộc khắc Thổ)", "5 và 0", "Trung tâm, Tây Nam, Đông Bắc")
    }

    /** Bộ màu widget hợp mệnh: nền 1, nền 2, giờ, nhiệt độ, chữ. */
    fun theme(hanh: String): List<String> = when (hanh) {
        "Kim" -> listOf("#F8FAFC", "#CBD5E1", "#0F172A", "#B45309", "#334155")
        "Mộc" -> listOf("#34D399", "#047857", "#FFFFFF", "#FDE047", "#ECFDF5")
        "Thủy" -> listOf("#1E3A8A", "#020617", "#FFFFFF", "#E2E8F0", "#BAE6FD")
        "Hỏa" -> listOf("#FB923C", "#BE123C", "#FFFFFF", "#FEF08A", "#FFFFFF")
        else -> listOf("#FDE68A", "#B45309", "#451A03", "#9A3412", "#78350F")
    }
}
