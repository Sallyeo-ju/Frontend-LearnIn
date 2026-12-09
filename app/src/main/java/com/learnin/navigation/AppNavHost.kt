package com.learnin.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.learnin.core.auth.Account
import com.learnin.core.auth.AuthDestination
import com.learnin.core.auth.AuthRepository
import com.learnin.core.auth.ForgotPasswordScreen
import com.learnin.core.auth.destination
import com.learnin.core.auth.LoginScreen
import com.learnin.core.auth.RegisterScreen
import com.learnin.core.auth.RoleSelectScreen
import com.learnin.core.model.UserRole
import com.learnin.core.ui.MainTab
import com.learnin.student.ui.screens.account.*
import com.learnin.student.ui.screens.chat.ChatListScreen
import com.learnin.student.ui.screens.chat.ChatScreen
import com.learnin.student.ui.screens.home.HomeScreen
import com.learnin.student.ui.screens.order.CheckoutScreen
import com.learnin.student.ui.screens.order.OrderDetailScreen
import com.learnin.student.ui.screens.order.OrderHistoryScreen
import com.learnin.student.ui.screens.order.ReviewScreen
import com.learnin.student.ui.screens.search.SearchScreen
import com.learnin.student.ui.screens.teacher.TeacherProfileScreen
import com.learnin.teacher.ui.*

object Routes {
    // shared
    const val LOGIN = "login"
    const val ROLE = "role"
    const val REGISTER = "register"
    const val FORGOT = "forgot_password"

    // student side
    const val EDUCATION_SETUP = "education_setup"
    const val EDUCATION_EDIT = "education_edit"
    const val HOME = "home"
    const val CHAT_LIST = "chat_list"
    const val ACCOUNT = "account"
    const val EDIT_PROFILE = "edit_profile"
    const val HISTORY = "history"
    const val TEACHER = "teacher/{id}"
    const val CHAT = "chat/{id}"
    const val CHECKOUT = "checkout/{id}"
    const val ORDER = "order/{id}"
    const val REVIEW = "review/{id}"
    const val SEARCH = "search?subject={subject}"

    // teacher side (prefixed "t_")
    const val T_BACKGROUND_SETUP = "t_background_setup"
    const val T_PREFS_EDIT = "t_prefs_edit"
    const val T_HOME = "t_home"
    const val T_CHAT_LIST = "t_chat_list"
    const val T_ACCOUNT = "t_account"
    const val T_EDIT_PROFILE = "t_edit_profile"
    const val T_HISTORY = "t_history"
    const val T_STUDENT = "t_student/{id}"
    const val T_CHAT = "t_chat/{id}"
    const val T_RECORD = "t_record/{id}"
    const val T_SCHEDULE = "t_schedule"
    const val T_COURSE_OUTLINE = "t_course_outline"
    const val T_REVENUE = "t_revenue"
    const val T_RATING = "t_rating"

    fun search(subject: String? = null): String =
        if (subject.isNullOrBlank()) "search"
        else "search?subject=${android.net.Uri.encode(subject)}"

    fun teacher(id: String) = "teacher/$id"
    fun chat(id: String) = "chat/$id"
    fun checkout(id: String) = "checkout/$id"
    fun order(id: String) = "order/$id"
    fun review(id: String) = "review/$id"
    fun tStudent(id: String) = "t_student/$id"
    fun tChat(id: String) = "t_chat/$id"
    fun tRecord(id: String) = "t_record/$id"
}

private val idArg = listOf(navArgument("id") { type = NavType.StringType })

/** Bottom-nav switching; each role has its own Beranda / Pesan / Akun destinations. */
private fun NavHostController.switchTab(role: UserRole, tab: MainTab) {
    val route = when (role) {
        UserRole.Student -> when (tab) {
            MainTab.Home -> Routes.HOME
            MainTab.Chat -> Routes.CHAT_LIST
            MainTab.Account -> Routes.ACCOUNT
        }
        UserRole.Teacher -> when (tab) {
            MainTab.Home -> Routes.T_HOME
            MainTab.Chat -> Routes.T_CHAT_LIST
            MainTab.Account -> Routes.T_ACCOUNT
        }
    }
    val root = if (role == UserRole.Student) Routes.HOME else Routes.T_HOME
    navigate(route) {
        popUpTo(root) { saveState = true }
        launchSingleTop = true
        restoreState = true
    }
}

@Composable
fun AppNavHost() {
    val nav = rememberNavController()
    val studentVm: AccountViewModel = viewModel()
    val teacherVm: TeacherAccountViewModel = viewModel()
    val studentProfile by studentVm.profile.collectAsState()
    val teacherAccount by teacherVm.account.collectAsState()

    /** Clears the whole auth flow off the back stack, so back never returns to login, register or setup. */
    fun toHome(role: UserRole) {
        val home = if (role == UserRole.Student) Routes.HOME else Routes.T_HOME
        nav.navigate(home) { popUpTo(0) { inclusive = true } }
    }

    fun setupRoute(role: UserRole) = if (role == UserRole.Student) Routes.EDUCATION_SETUP else Routes.T_BACKGROUND_SETUP

    /** Sends a signed-in account to wherever it left off: role selection, setup, or home. */
    fun continueFrom(account: Account) {
        when (val d = account.destination) {
            AuthDestination.ChooseRole -> nav.navigate(Routes.ROLE) { popUpTo(0) { inclusive = true } }
            is AuthDestination.Setup -> nav.navigate(setupRoute(d.role)) { popUpTo(0) { inclusive = true } }
            is AuthDestination.Home -> toHome(d.role)
        }
    }

    fun signOut() {
        AuthRepository.signOut()
        nav.navigate(Routes.LOGIN) { popUpTo(0) }
    }

    NavHost(navController = nav, startDestination = Routes.LOGIN) {
        // ---------- Shared ----------
        composable(Routes.LOGIN) {
            LoginScreen(
                onSignedIn = ::continueFrom,
                onGetStarted = { nav.navigate(Routes.REGISTER) },
                onForgotPassword = { nav.navigate(Routes.FORGOT) },
            )
        }
        composable(Routes.REGISTER) {
            // Account created -> role selection comes right after, and registering is not a place to go back to.
            RegisterScreen(
                onRegistered = { nav.navigate(Routes.ROLE) { popUpTo(0) { inclusive = true } } },
                onBack = { nav.popBackStack() },
            )
        }
        composable(Routes.FORGOT) {
            ForgotPasswordScreen(onBack = { nav.popBackStack() })
        }
        composable(Routes.ROLE) {
            RoleSelectScreen(onContinue = { role ->
                // Saved the moment it is chosen, so quitting here and signing in again resumes at the setup step.
                AuthRepository.chooseRole(role)
                AuthRepository.current.value?.let { acct ->
                    if (role == UserRole.Student) studentVm.startNewProfile(acct.name, acct.email)
                    else teacherVm.startNewAccount(acct.name, acct.email)
                }
                nav.navigate(setupRoute(role)) { popUpTo(Routes.ROLE) { inclusive = true } }
            })
        }

        // ---------- Student ----------
        composable(Routes.EDUCATION_SETUP) {
            EducationScreen(onboarding = true, onDone = { AuthRepository.completeOnboarding(); toHome(UserRole.Student) }, onCancel = { nav.popBackStack() })
        }
        composable(Routes.HOME) {
            HomeScreen(
                onTabSelected = { nav.switchTab(UserRole.Student, it) },
                onOrderClick = { nav.navigate(Routes.order(it)) },
                onSearchClick = { nav.navigate(Routes.search()) },
                onSubjectClick = { subject -> nav.navigate(Routes.search(subject)) },
                onViewAllBookings = { nav.navigate(Routes.HISTORY) },
                accountName = studentProfile.name,
            )
        }
        composable(Routes.CHAT_LIST) {
            ChatListScreen({ nav.switchTab(UserRole.Student, it) }, { nav.navigate(Routes.chat(it)) }, accountName = studentProfile.name)
        }
        composable(Routes.ACCOUNT) {
            AccountScreen(
                onTabSelected = { nav.switchTab(UserRole.Student, it) },
                onEditProfile = { nav.navigate(Routes.EDIT_PROFILE) },
                onHistory = { nav.navigate(Routes.HISTORY) },
                onLogout = ::signOut,
            )
        }
        composable(Routes.TEACHER, idArg) { entry ->
            val id = entry.arguments!!.getString("id")!!
            TeacherProfileScreen(id, onBack = { nav.popBackStack() }, onBookingSent = { nav.navigate(Routes.chat(id)) })
        }
        composable(Routes.CHAT, idArg) { entry ->
            val id = entry.arguments!!.getString("id")!!
            ChatScreen(
                id,
                onBack = { nav.popBackStack() },
                onOpenOrder = { nav.navigate(Routes.order(it)) },
                onPay = { nav.navigate(Routes.checkout(it)) },
            )
        }
        composable(Routes.CHECKOUT, idArg) { entry ->
            CheckoutScreen(
                orderId = entry.arguments!!.getString("id")!!,
                onBack = { nav.popBackStack() },
                onDone = { nav.popBackStack() }, // back to wherever the student came from; it now shows "Terjadwal"
            )
        }
        composable(Routes.EDIT_PROFILE) {
            EditProfileScreen(onBack = { nav.popBackStack() }, onEditEducation = { nav.navigate(Routes.EDUCATION_EDIT) })
        }
        composable(Routes.EDUCATION_EDIT) {
            EducationScreen(onboarding = false, onDone = { nav.popBackStack() }, onCancel = { nav.popBackStack() })
        }
        composable(Routes.HISTORY) {
            OrderHistoryScreen(onBack = { nav.popBackStack() }, onOrderClick = { nav.navigate(Routes.order(it)) })
        }
        composable(Routes.ORDER, idArg) { entry ->
            OrderDetailScreen(
                orderId = entry.arguments!!.getString("id")!!,
                onBack = { nav.popBackStack() },
                onReorder = { nav.navigate(Routes.teacher(it)) },
                onPay = { nav.navigate(Routes.checkout(it)) },
                onReview = { nav.navigate(Routes.review(it)) },
            )
        }
        composable(Routes.REVIEW, idArg) { entry ->
            ReviewScreen(
                orderId = entry.arguments!!.getString("id")!!,
                onBack = { nav.popBackStack() },
                onDone = { nav.popBackStack() },
            )
        }

        composable(
            Routes.SEARCH,
            arguments = listOf(
                navArgument("subject"){
                    type = NavType.StringType
                    nullable = true
                    defaultValue = null
                }
            ),
        ) { entry ->
            val initialSubject = entry.arguments?.getString("subject")

            SearchScreen(
                initialSubject = initialSubject,
                onBack = { nav.popBackStack() },
                onTeacherClick = { nav.navigate(Routes.teacher(it))}
            )
        }

        // ---------- Teacher ----------
        composable(Routes.T_BACKGROUND_SETUP) {
            TeacherBackgroundScreen(onboarding = true, onDone = { AuthRepository.completeOnboarding(); toHome(UserRole.Teacher) }, onCancel = { nav.popBackStack() })
        }
        composable(Routes.T_PREFS_EDIT) {
            TeacherBackgroundScreen(onboarding = false, onDone = { nav.popBackStack() }, onCancel = { nav.popBackStack() })
        }
        composable(Routes.T_HOME) {
            TeacherHomeScreen(
                teacherName = teacherAccount.name,
                onTabSelected = { nav.switchTab(UserRole.Teacher, it) },
                onStudentClick = { nav.navigate(Routes.tStudent(it)) },
                onBookingClick = { nav.navigate(Routes.tRecord(it)) },
                onViewAllBookings = { nav.navigate(Routes.T_HISTORY) },
                onManageSchedule = { nav.navigate(Routes.T_SCHEDULE) },
                onManageCourseOutline = { nav.navigate(Routes.T_COURSE_OUTLINE) },
                onRevenueClick = { nav.navigate(Routes.T_REVENUE)},
                onRatingClick = { nav.navigate(Routes.T_RATING)},
                onCompletedClick = {nav.navigate(Routes.T_HISTORY)}
            )
        }
        composable(Routes.T_CHAT_LIST) {
            TeacherChatListScreen(teacherAccount.name, { nav.switchTab(UserRole.Teacher, it) }, { nav.navigate(Routes.tChat(it)) })
        }
        composable(Routes.T_ACCOUNT) {
            TeacherAccountScreen(
                onTabSelected = { nav.switchTab(UserRole.Teacher, it) },
                onEditProfile = { nav.navigate(Routes.T_EDIT_PROFILE) },
                onHistory = { nav.navigate(Routes.T_HISTORY) },
                onLogout = ::signOut,
            )
        }
        composable(Routes.T_STUDENT, idArg) { entry ->
            val id = entry.arguments!!.getString("id")!!
            StudentProfileScreen(id, onBack = { nav.popBackStack() }, onContact = { nav.navigate(Routes.tChat(id)) })
        }
        composable(Routes.T_CHAT, idArg) { entry ->
            TeacherChatScreen(
                entry.arguments!!.getString("id")!!,
                onBack = { nav.popBackStack() },
                onOpenBooking = { nav.navigate(Routes.tRecord(it)) },
            )
        }
        composable(Routes.T_EDIT_PROFILE) {
            TeacherEditProfileScreen(onBack = { nav.popBackStack() }, onEditPreferences = { nav.navigate(Routes.T_PREFS_EDIT) })
        }
        composable(Routes.T_HISTORY) {
            TeacherHistoryScreen(onBack = { nav.popBackStack() }, onRecordClick = { nav.navigate(Routes.tRecord(it)) })
        }
        composable(Routes.T_RECORD, idArg) { entry ->
            TeacherRecordDetailScreen(entry.arguments!!.getString("id")!!, onBack = { nav.popBackStack() })
        }

        composable(Routes.T_SCHEDULE){
            TeacherSchedulePlaceholderScreen(onBack = { nav.popBackStack() })
        }

        composable(Routes.T_COURSE_OUTLINE){
            TeacherCourseOutlineScreen(onBack = { nav.popBackStack() })
        }

        composable(Routes.T_REVENUE) {
            TeacherRevenueScreen(
                onBack = { nav.popBackStack() },
                onRecordClick = { id -> nav.navigate(Routes.tRecord(id)) },
            )
        }

        composable(Routes.T_RATING) {
            TeacherRatingScreen(
                onBack = { nav.popBackStack() },
                onRecordClick = { id -> nav.navigate(Routes.tRecord(id)) },
            )
        }
    }
}
