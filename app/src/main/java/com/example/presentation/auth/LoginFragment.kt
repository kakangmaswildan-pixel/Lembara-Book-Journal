package com.example.presentation.auth

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.core.view.isVisible
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.navigation.fragment.findNavController
import com.example.LembaraApplication
import com.example.R
import com.example.databinding.FragmentLoginBinding
import com.example.presentation.common.LembaraViewModelFactory
import kotlinx.coroutines.launch

class LoginFragment : Fragment() {

    private var _binding: FragmentLoginBinding? = null
    private val binding get() = _binding!!

    private val viewModel: AuthViewModel by viewModels {
        val app = requireActivity().application as LembaraApplication
        LembaraViewModelFactory { AuthViewModel(app.authRepository) }
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentLoginBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        setupListeners()
        observeUiState()

        val app = requireActivity().application as LembaraApplication
        viewModel.checkExistingSession(
            context = requireActivity(),
            googleSignInClient = app.googleSignInClient
        )
    }

    private fun setupListeners() {
        binding.btnGoogleSignIn.setOnClickListener {
            val app = requireActivity().application as LembaraApplication
            viewModel.clearErrors()
            viewModel.signInWithGoogle(
                context = requireActivity(),
                googleSignInClient = app.googleSignInClient
            )
        }
    }

    private fun observeUiState() {
        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                viewModel.uiState.collect { state ->
                    binding.cardFirebaseNotice.isVisible = !state.isFirebaseConfigured

                    binding.tvLoginError.isVisible = !state.generalError.isNullOrBlank()
                    binding.tvLoginError.text = state.generalError
                    binding.tvLoginChecking.isVisible = state.isCheckingSession

                    val busy = state.isLoading || state.isCheckingSession
                    binding.progressLogin.isVisible = busy
                    binding.btnGoogleSignIn.isEnabled = !busy
                    binding.btnGoogleSignIn.text =
                        if (busy) "" else getString(R.string.auth_action_google_sign_in)

                    if (state.isAuthenticated) {
                        viewModel.resetNavigationState()
                        val navController = findNavController()
                        if (navController.currentDestination?.id == R.id.loginFragment) {
                            navController.navigate(R.id.action_login_to_home)
                        }
                    }
                }
            }
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
