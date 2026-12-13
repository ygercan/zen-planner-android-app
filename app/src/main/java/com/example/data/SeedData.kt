package com.example.data

import com.example.model.*
import com.example.util.DateUtils

object SeedData {
    val DEFAULT_MODULES: List<ModuleConfig> = listOf(
        TabId.TODAY,
        TabId.WORK,
        TabId.CALENDAR,
        TabId.FINANCE,
        TabId.GROCERIES,
        TabId.SELFCARE,
        TabId.FITNESS,
        TabId.HABITS,
        TabId.NOTES
    ).map {
        ModuleConfig(id = it, label = it.defaultLabel, enabled = true)
    }

    fun createSeedData(): PlannerState {
        val todayIso = DateUtils.getTodayIso()
        val week = DateUtils.getWeekDays(todayIso)
        val monthKey = DateUtils.getMonthKey(todayIso)
        val mon = week[0].iso
        val tue = week[1].iso
        val wed = week[2].iso
        val thu = week[3].iso
        val fri = week[4].iso
        val sat = week[5].iso
        val sun = week[6].iso

        return PlannerState(
            selectedDayIndex = DateUtils.getDayOfWeekIndex(todayIso),
            themeMode = ThemeMode.SYSTEM,
            modules = DEFAULT_MODULES,
            waterGlasses = 6,
            waterGoal = 8,
            mood = MoodLevel.HIGH,
            monthlyBudget = 28000.0,
            monthlyIncome = 65000.0,
            tasks = listOf(
                Task("t1", "Yeni ürün açılış sayfası taslağını bitir", TaskCategory.WORK, TaskPriority.HIGH, true, mon),
                Task("t2", "API sürüm notlarını ve release akışını test et", TaskCategory.WORK, TaskPriority.MEDIUM, true, mon),
                Task("t3", "Tasarım sistemi token temizliği", TaskCategory.WORK, TaskPriority.LOW, false, mon, reminderTime = "14:00"),
                Task("t4", "Haftalık sprint hedeflerini gözden geçir", TaskCategory.WORK, TaskPriority.MEDIUM, false, tue, carryover = true),
                Task("t5", "Güneş gözlüğü çerçevesini tamire bırak", TaskCategory.PRIVATE, TaskPriority.MEDIUM, true, mon),
                Task("t6", "Akşam yemeği için taze sebze al", TaskCategory.PRIVATE, TaskPriority.LOW, true, mon),
                Task("t7", "Kitaptan 25 sayfa oku", TaskCategory.PRIVATE, TaskPriority.LOW, true, mon),
                Task("t8", "Hediye listesini netleştir", TaskCategory.PRIVATE, TaskPriority.MEDIUM, false, thu, carryover = true),
                Task("t9", "Müşteri geri bildirimlerini özetle", TaskCategory.WORK, TaskPriority.HIGH, true, tue),
                Task("t10", "Mobil responsive testleri tamamla", TaskCategory.WORK, TaskPriority.MEDIUM, false, tue),
                Task("t11", "Eczane reçetesini teslim al", TaskCategory.PRIVATE, TaskPriority.MEDIUM, true, tue),
                Task("t12", "Hafta ortası mimari doküman güncellemesi", TaskCategory.WORK, TaskPriority.MEDIUM, false, wed),
                Task("t13", "Diş hekimi randevusuna hazırlan", TaskCategory.PRIVATE, TaskPriority.HIGH, true, wed),
                Task("t14", "Performans metrikleri raporu", TaskCategory.WORK, TaskPriority.HIGH, true, thu),
                Task("t15", "Kuru temizlemeden kıyafetleri al", TaskCategory.PRIVATE, TaskPriority.LOW, true, thu),
                Task("t16", "Demo sunumu slaytlarını prova et", TaskCategory.WORK, TaskPriority.HIGH, false, fri),
                Task("t17", "Hafta sonu yürüyüş rotasını seç", TaskCategory.PRIVATE, TaskPriority.LOW, false, sat),
                Task("t18", "Haftalık planı gözden geçir", TaskCategory.PRIVATE, TaskPriority.MEDIUM, false, sun)
            ),
            dayLogs = mapOf(
                mon to DayLog(6, MoodLevel.HIGH, listOf("s1", "s2", "s3", "s4", "s6"), listOf("r1", "r2", "r3", "r8", "r9"), listOf("tr1", "tr2", "tr3")),
                tue to DayLog(5, MoodLevel.MID, listOf("s1", "s2", "s4"), listOf("r1", "r2", "r4", "r8"), listOf("tr1", "tr2")),
                wed to DayLog(4, MoodLevel.MID, listOf("s1", "s3"), listOf("r1", "r3"), listOf("tr1")),
                thu to DayLog(8, MoodLevel.HIGH, listOf("s1", "s2", "s3", "s4", "s5", "s6", "s7"), listOf("r1", "r2", "r3", "r4", "r5", "r6", "r7", "r8"), listOf("tr1", "tr2", "tr3", "tr4")),
                fri to DayLog(2, MoodLevel.LOW, listOf("s1"), listOf("r1"), emptyList()),
                sat to DayLog(5, MoodLevel.HIGH, listOf("s1", "s2", "s3"), listOf("r1", "r2", "r3", "r8"), listOf("tr1", "tr2")),
                sun to DayLog(4, MoodLevel.MID, listOf("s1", "s3"), listOf("r1", "r2"), listOf("tr1"))
            ),
            schedule = listOf(
                ScheduleBlock("s1", "08:00", "Güne başlangıç, su ve kahve ritüeli", "30 dk", true),
                ScheduleBlock("s2", "09:00", "Derin çalışma bloğu: Ürün arayüzü", "90 dk", true),
                ScheduleBlock("s3", "11:00", "Kısa yürüyüş ve esneme", "25 dk", true),
                ScheduleBlock("s4", "13:00", "Öğle yemeği ve ekransız mola", "45 dk", true),
                ScheduleBlock("s5", "14:30", "Kod incelemesi ve test otomasyonu", "90 dk", false),
                ScheduleBlock("s6", "18:00", "Kuvvet antrenmanı (Üst vücut)", "50 dk", true),
                ScheduleBlock("s7", "21:30", "Akşam bakımı ve gün kapanışı", "20 dk", false)
            ),
            trackerChecks = listOf(
                TrackerCheck("tr1", "D3 + K2 Vitamini", true),
                TrackerCheck("tr2", "Magnezyum Glisinat", true),
                TrackerCheck("tr3", "Omega-3", true),
                TrackerCheck("tr4", "20 dk meditasyon / nefes", false)
            ),
            events = listOf(
                CalendarEvent("e1", mon, "Ürün tasarım senkronu", EventCategory.WORK, true),
                CalendarEvent("e2", wed, "Diş hekimi kontrolü", EventCategory.SELFCARE),
                CalendarEvent("e3", fri, "Yeni sürüm demo sunumu", EventCategory.WORK, true),
                CalendarEvent("e4", sun, "Pazar kahvaltısı & aile ziyareti", EventCategory.PRIVATE, true),
                CalendarEvent("e5", DateUtils.addDays(todayIso, 5), "Koşu kulübü 5K", EventCategory.FITNESS),
                CalendarEvent("e6", "$monthKey-24", "Aylık finans kapanışı", EventCategory.WORK)
            ),
            groceries = listOf(
                GroceryItem("g1", GroceryListId.WEEKLY, "Avokado (3 adet)", GroceryCategory.MARKET, false),
                GroceryItem("g2", GroceryListId.WEEKLY, "Süzme yoğurt & yulaf", GroceryCategory.MARKET, true),
                GroceryItem("g3", GroceryListId.WEEKLY, "Somon fileto", GroceryCategory.MARKET, false),
                GroceryItem("g4", GroceryListId.WEEKLY, "Taze ıspanak & roka", GroceryCategory.MARKET, true),
                GroceryItem("g5", GroceryListId.ESSENTIALS, "Filtre kahve çekirdeği", GroceryCategory.MARKET, false),
                GroceryItem("g6", GroceryListId.ESSENTIALS, "Bulaşık makinesi tableti", GroceryCategory.EV, false),
                GroceryItem("g7", GroceryListId.ESSENTIALS, "Zeytinyağı (Soğuk sıkım)", GroceryCategory.MARKET, true)
            ),
            routineSteps = listOf(
                RoutineStep("r1", RoutinePeriod.MORNING, "Nazik Yüz Temizleme Jeli", RoutineTag.TEMIZLE, true, "CeraVe Foaming"),
                RoutineStep("r2", RoutinePeriod.MORNING, "C Vitamini Aydınlatıcı Serum", RoutineTag.SERUM, true, "L-Ascorbic %15"),
                RoutineStep("r3", RoutinePeriod.MORNING, "Hyaluronik Asit Nemlendirici", RoutineTag.NEMLENDIR, true, "Bariyer Kremi"),
                RoutineStep("r4", RoutinePeriod.MORNING, "SPF 50+ Güneş Koruyucu", RoutineTag.SPF, false, "Mat bitişli"),
                RoutineStep("r5", RoutinePeriod.NIGHT, "Çift Aşamalı Temizlik", RoutineTag.TEMIZLE, false, "Temizleme yağı + jel"),
                RoutineStep("r6", RoutinePeriod.NIGHT, "Niacinamide %10 Serum", RoutineTag.SERUM, false, "Gözenek bakımı"),
                RoutineStep("r7", RoutinePeriod.NIGHT, "Onarıcı Gece Kremi", RoutineTag.NEMLENDIR, false, "Seramid kompleks"),
                RoutineStep("r8", RoutinePeriod.OTHER, "Kuru Fırçalama & Duş", RoutineTag.TAKVIYE, true, "Haftada 3 gün"),
                RoutineStep("r9", RoutinePeriod.OTHER, "Göz Altı Peptit Bakımı", RoutineTag.SERUM, true, "Soğuk aplikatör")
            ),
            workouts = listOf(
                WorkoutEntry("w1", "$monthKey-01", "Üst Vücut Kuvvet", WorkoutType.KUVVET, 50, true),
                WorkoutEntry("w2", "$monthKey-03", "Tempo Koşu 5K", WorkoutType.KARDIYO, 35, true),
                WorkoutEntry("w3", "$monthKey-05", "Bacak & Core", WorkoutType.KUVVET, 55, true),
                WorkoutEntry("w4", todayIso, "Sabah Mobilite & Yoga", WorkoutType.MOBILITE, 30, true),
                WorkoutEntry("w5", DateUtils.addDays(todayIso, 2), "Full Body Kettlebell", WorkoutType.KUVVET, 45, false)
            ),
            weeklyWorkoutGoal = 5,
            habits = listOf(
                HabitItem(
                    id = "h1",
                    name = "Güne 500 ml su ile başla",
                    days = listOf(true, true, true, true, true, true, false),
                    completedDates = (1..6).map { DateUtils.addDays(todayIso, -it) }.sorted(),
                    bestStreak = 6,
                    reminderTime = "20:30"
                ),
                HabitItem(
                    id = "h2",
                    name = "30 dk derin okuma",
                    days = listOf(true, true, false, true, true, true, false),
                    completedDates = listOf(
                        DateUtils.addDays(todayIso, -5),
                        DateUtils.addDays(todayIso, -4),
                        DateUtils.addDays(todayIso, -2),
                        DateUtils.addDays(todayIso, -1)
                    ).sorted(),
                    bestStreak = 4
                ),
                HabitItem(
                    id = "h3",
                    name = "22:30 sonrası ekransız",
                    days = listOf(true, false, true, true, true, false, false),
                    completedDates = listOf(
                        DateUtils.addDays(todayIso, -3),
                        DateUtils.addDays(todayIso, -2),
                        DateUtils.addDays(todayIso, -1)
                    ).sorted(),
                    bestStreak = 3
                ),
                HabitItem(
                    id = "h4",
                    name = "Günlük 8.000+ adım",
                    days = listOf(true, true, true, false, true, true, false),
                    completedDates = listOf(
                        DateUtils.addDays(todayIso, -4),
                        DateUtils.addDays(todayIso, -3),
                        DateUtils.addDays(todayIso, -1)
                    ).sorted(),
                    bestStreak = 5
                ),
                HabitItem(
                    id = "h5",
                    name = "Şekersiz beslenme",
                    days = listOf(true, true, true, true, false, true, false),
                    completedDates = listOf(
                        DateUtils.addDays(todayIso, -2),
                        DateUtils.addDays(todayIso, -1)
                    ).sorted(),
                    bestStreak = 4
                )
            ),
            unlockedHabitBadges = listOf("first_spark", "three_day_flow"),
            notes = listOf(
                NotePage(
                    id = "n1",
                    title = "Ürün & Yaşam Vizyonu",
                    fontFamily = NoteFontFamily.SANS,
                    content = "Odak Noktalarım\n• Tek bir sade sistem kur, dağınık uygulamaları azalt\n• Her sabah ilk 90 dakika yalnızca üretime ayır\n• Haftalık spor ve uyku düzenini koru\n\nSonraki Adımlar\n[x] Zen Planner mobil sürümünü test et\n[ ] Finans aylık özetini kontrol et",
                    updatedAt = "Bugün"
                ),
                NotePage(
                    id = "n2",
                    title = "İçerik Fikirleri",
                    fontFamily = NoteFontFamily.SERIF,
                    content = "Kısa Video / Demo Serisi\n1. Karmaşık araçlar yerine tek ekran sakin planlayıcı\n2. Günde 3 öncelikle zihni boşaltma yöntemi\n\n> Sadelik, gereksizi çıkarmaktır.",
                    updatedAt = "Dün"
                )
            ),
            incomes = listOf(
                IncomeItem("inc1", "$monthKey-01", "Aylık Maaş", IncomeCategory.MAAS, 52000.0),
                IncomeItem("inc2", todayIso, "Danışmanlık / Freelance", IncomeCategory.FREELANCE, 13000.0)
            ),
            expenses = listOf(
                ExpenseItem("ex1", todayIso, "Haftalık taze market", ExpenseCategory.MARKET, 1450.0),
                ExpenseItem("ex2", DateUtils.addDays(todayIso, -1), "Kahve & çalışma molası", ExpenseCategory.YEME_ICME, 280.0),
                ExpenseItem("ex3", DateUtils.addDays(todayIso, -2), "Şehir içi ulaşım kartı", ExpenseCategory.ULASIM, 650.0),
                ExpenseItem("ex4", DateUtils.addDays(todayIso, -3), "Cilt bakım serumu", ExpenseCategory.KISISEL, 890.0),
                ExpenseItem("ex5", "$monthKey-02", "Fiber internet faturası", ExpenseCategory.FATURALAR, 520.0)
            ),
            bills = listOf(
                BillItem("b1", "Kira & Aidat", 14500.0, 1, true),
                BillItem("b2", "Elektrik & Su", 1150.0, 12, false),
                BillItem("b3", "Fiber İnternet", 520.0, 5, true),
                BillItem("b4", "Spor Salonu Üyeliği", 1850.0, 15, false),
                BillItem("b5", "Bulut & Yazılım Abonelikleri", 980.0, 20, false)
            )
        )
    }

    fun createEmptyState(): PlannerState {
        return PlannerState(
            selectedDayIndex = DateUtils.getDayOfWeekIndex(DateUtils.getTodayIso()),
            themeMode = ThemeMode.SYSTEM,
            modules = DEFAULT_MODULES,
            waterGlasses = 0,
            waterGoal = 8,
            mood = MoodLevel.MID,
            monthlyBudget = 0.0,
            monthlyIncome = 0.0,
            weeklyWorkoutGoal = 4
        )
    }
}
