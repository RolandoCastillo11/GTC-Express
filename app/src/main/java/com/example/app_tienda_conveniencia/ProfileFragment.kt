package com.example.app_tienda_conveniencia

import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.TextView
import androidx.fragment.app.Fragment

class ProfileFragment : Fragment() {

    private lateinit var nameTextView: TextView
    private lateinit var roleBadgeTextView: TextView
    private lateinit var emailTextView: TextView
    private lateinit var addressTextView: TextView
    private lateinit var phoneTextView: TextView
    private lateinit var curpTextView: TextView
    private lateinit var rfcTextView: TextView
    private lateinit var myOrdersButton: Button
    private lateinit var myReturnsButton: Button
    private lateinit var logoutButton: Button
    private lateinit var editProfileButton: Button

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        return inflater.inflate(R.layout.fragment_profile, container, false)
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        nameTextView = view.findViewById(R.id.nameTextView)
        roleBadgeTextView = view.findViewById(R.id.roleBadgeTextView)
        emailTextView = view.findViewById(R.id.emailTextView)
        addressTextView = view.findViewById(R.id.addressTextView)
        phoneTextView = view.findViewById(R.id.phoneTextView)
        curpTextView = view.findViewById(R.id.curpTextView)
        rfcTextView = view.findViewById(R.id.rfcTextView)
        myOrdersButton = view.findViewById(R.id.myOrdersButton)
        myReturnsButton = view.findViewById(R.id.myReturnsButton)
        logoutButton = view.findViewById(R.id.logoutButton)
        editProfileButton = view.findViewById(R.id.editProfileButton)

        setupButtons()
        observeUserSession()
    }

    private fun setupButtons() {
        myOrdersButton.setOnClickListener {
            startActivity(Intent(activity, OrderHistoryActivity::class.java))
        }

        myReturnsButton.setOnClickListener {
            startActivity(Intent(activity, ReturnHistoryActivity::class.java))
        }

        editProfileButton.setOnClickListener {
            startActivity(Intent(activity, EditProfileActivity::class.java))
        }

        logoutButton.setOnClickListener {
            SessionManager.logout()
            val intent = Intent(activity, MainActivity::class.java)
            intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
            startActivity(intent)
            activity?.finish()
        }
    }

    private fun observeUserSession() {
        SessionManager.currentClient.observe(viewLifecycleOwner) { client ->
            client?.let { updateUiForClient(it) }
        }

        SessionManager.currentEmployee.observe(viewLifecycleOwner) { employee ->
            employee?.let { updateUiForEmployee(it) }
        }
    }

    private fun updateUiForClient(client: Cliente) {
        nameTextView.text = "${client.nombre} ${client.apellidos}"
        roleBadgeTextView.text = "CLIENTE"
        emailTextView.text = client.correo
        addressTextView.text = AddressUtils.stripCoords(client.direccion).ifBlank { "Sin dirección" }
        phoneTextView.text = client.telefono
        curpTextView.text = client.curp
        rfcTextView.text = client.rfc?.takeIf { it.isNotBlank() } ?: "No registrado"
        myOrdersButton.visibility = View.VISIBLE
        myReturnsButton.visibility = View.VISIBLE
        editProfileButton.visibility = View.VISIBLE
    }

    private fun updateUiForEmployee(employee: Empleado) {
        nameTextView.text = "${employee.nombre} ${employee.apellidos}"
        roleBadgeTextView.text = when {
            SessionManager.isAdmin -> "ADMINISTRADOR"
            SessionManager.isDriver -> "REPARTIDOR"
            else -> "CAJERO / STAFF"
        }
        emailTextView.text = employee.correo
        addressTextView.text = AddressUtils.stripCoords(employee.direccion).ifBlank { "Sin dirección" }
        phoneTextView.text = employee.telefono
        curpTextView.text = employee.curp
        rfcTextView.text = employee.rfc?.takeIf { it.isNotBlank() } ?: "No registrado"
        myOrdersButton.visibility = View.GONE
        myReturnsButton.visibility = View.GONE
        editProfileButton.visibility = View.VISIBLE
    }
}
