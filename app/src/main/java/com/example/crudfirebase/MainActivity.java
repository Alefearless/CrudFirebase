package com.example.crudfirebase;

import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.QueryDocumentSnapshot;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class MainActivity extends AppCompatActivity {

    // Variables para las vistas
    private EditText etNombre, etEmail, etTelefono;
    private Button btnGuardar, btnActualizar;
    private TextView tvSeleccionado;
    private RecyclerView rvUsuarios;

    // Variables para Firebase y datos
    private FirebaseFirestore db;
    private List<Usuario> listaUsuarios;
    private UsuarioAdapter adapter;
    private Usuario usuarioSeleccionado = null;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        // INICIALIZAR FIREBASE FIRESTORE
        db = FirebaseFirestore.getInstance();

        // VINCULAR VISTAS CON XML
        vincularVistas();

        // CONFIGURAR RECYCLERVIEW
        configurarRecyclerView();

        // CONFIGURAR BOTONES
        configurarBotones();

        // CARGAR DATOS INICIALES
        cargarUsuarios();
    }

    private void vincularVistas() {
        etNombre = findViewById(R.id.etNombre);
        etEmail = findViewById(R.id.etEmail);
        etTelefono = findViewById(R.id.etTelefono);
        btnGuardar = findViewById(R.id.btnGuardar);
        btnActualizar = findViewById(R.id.btnActualizar);
        tvSeleccionado = findViewById(R.id.tvSeleccionado);
        rvUsuarios = findViewById(R.id.rvUsuarios);
    }

    private void configurarRecyclerView() {
        listaUsuarios = new ArrayList<>();
        adapter = new UsuarioAdapter(listaUsuarios, new UsuarioAdapter.OnItemClickListener() {
            @Override
            public void onItemClick(Usuario usuario) {
                // CLICK NORMAL: Seleccionar para editar
                usuarioSeleccionado = usuario;
                etNombre.setText(usuario.getNombre());
                etEmail.setText(usuario.getEmail());
                etTelefono.setText(usuario.getTelefono());
                tvSeleccionado.setText("Editando: " + usuario.getNombre());
            }

            @Override
            public void onLongItemClick(Usuario usuario) {
                // LONG CLICK: Eliminar usuario
                eliminarUsuario(usuario);
            }
        });

        rvUsuarios.setLayoutManager(new LinearLayoutManager(this));
        rvUsuarios.setAdapter(adapter);
    }

    private void configurarBotones() {
        // BOTÓN GUARDAR (CREATE)
        btnGuardar.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                guardarUsuario();
            }
        });

        // BOTÓN ACTUALIZAR (UPDATE)
        btnActualizar.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                actualizarUsuario();
            }
        });
    }

    // ==================== OPERACIONES CRUD ====================

    // CREATE - Guardar nuevo usuario
    private void guardarUsuario() {
        String nombre = etNombre.getText().toString().trim();
        String email = etEmail.getText().toString().trim();
        String telefono = etTelefono.getText().toString().trim();

        // Validar campos
        if (nombre.isEmpty() || email.isEmpty()) {
            Toast.makeText(this, "Nombre y email son obligatorios", Toast.LENGTH_SHORT).show();
            return;
        }

        // Crear mapa de datos
        Map<String, Object> usuario = new HashMap<>();
        usuario.put("nombre", nombre);
        usuario.put("email", email);
        usuario.put("telefono", telefono);

        // Guardar en Firestore
        db.collection("usuarios")
                .add(usuario)
                .addOnSuccessListener(documentReference -> {
                    Toast.makeText(MainActivity.this, "✅ Usuario guardado", Toast.LENGTH_SHORT).show();
                    limpiarCampos();
                    cargarUsuarios(); // Recargar lista
                })
                .addOnFailureListener(e -> {
                    Toast.makeText(MainActivity.this, "❌ Error al guardar", Toast.LENGTH_SHORT).show();
                });
    }

    // READ - Cargar lista de usuarios
    private void cargarUsuarios() {
        db.collection("usuarios")
                .get()
                .addOnCompleteListener(task -> {
                    if (task.isSuccessful()) {
                        listaUsuarios.clear();
                        for (QueryDocumentSnapshot document : task.getResult()) {
                            Usuario usuario = new Usuario();
                            usuario.setId(document.getId());
                            usuario.setNombre(document.getString("nombre"));
                            usuario.setEmail(document.getString("email"));
                            usuario.setTelefono(document.getString("telefono"));
                            listaUsuarios.add(usuario);
                        }
                        adapter.notifyDataSetChanged();
                    } else {
                        Toast.makeText(MainActivity.this, "❌ Error al cargar usuarios", Toast.LENGTH_SHORT).show();
                    }
                });
    }

    // UPDATE - Actualizar usuario existente
    private void actualizarUsuario() {
        if (usuarioSeleccionado == null) {
            Toast.makeText(this, "⚠️ Selecciona un usuario primero", Toast.LENGTH_SHORT).show();
            return;
        }

        String nombre = etNombre.getText().toString().trim();
        String email = etEmail.getText().toString().trim();
        String telefono = etTelefono.getText().toString().trim();

        if (nombre.isEmpty() || email.isEmpty()) {
            Toast.makeText(this, "Nombre y email son obligatorios", Toast.LENGTH_SHORT).show();
            return;
        }

        // Actualizar datos
        Map<String, Object> updates = new HashMap<>();
        updates.put("nombre", nombre);
        updates.put("email", email);
        updates.put("telefono", telefono);

        db.collection("usuarios").document(usuarioSeleccionado.getId())
                .update(updates)
                .addOnSuccessListener(aVoid -> {
                    Toast.makeText(MainActivity.this, "✅ Usuario actualizado", Toast.LENGTH_SHORT).show();
                    limpiarCampos();
                    usuarioSeleccionado = null;
                    tvSeleccionado.setText("Selecciona un usuario de la lista");
                    cargarUsuarios();
                })
                .addOnFailureListener(e -> {
                    Toast.makeText(MainActivity.this, "❌ Error al actualizar", Toast.LENGTH_SHORT).show();
                });
    }

    // DELETE - Eliminar usuario
    private void eliminarUsuario(Usuario usuario) {
        db.collection("usuarios").document(usuario.getId())
                .delete()
                .addOnSuccessListener(aVoid -> {
                    Toast.makeText(MainActivity.this, "🗑️ Usuario eliminado", Toast.LENGTH_SHORT).show();
                    cargarUsuarios();
                    if (usuarioSeleccionado != null && usuarioSeleccionado.getId().equals(usuario.getId())) {
                        limpiarCampos();
                        usuarioSeleccionado = null;
                        tvSeleccionado.setText("Selecciona un usuario de la lista");
                    }
                })
                .addOnFailureListener(e -> {
                    Toast.makeText(MainActivity.this, "❌ Error al eliminar", Toast.LENGTH_SHORT).show();
                });
    }

    private void limpiarCampos() {
        etNombre.setText("");
        etEmail.setText("");
        etTelefono.setText("");
    }
}