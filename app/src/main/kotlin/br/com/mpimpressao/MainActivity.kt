package br.com.mpimpressao

import android.Manifest
import android.app.Activity
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothManager
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothSocket
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import java.util.UUID
import kotlin.concurrent.thread

class MainActivity : Activity() {

    private val bluetoothUuid =
        UUID.fromString("00001101-0000-1000-8000-00805F9B34FB")

    private var impressora: BluetoothSocket? = null
    private lateinit var status: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val layout = LinearLayout(this)
        layout.orientation = LinearLayout.VERTICAL
        layout.setPadding(35, 45, 35, 35)

        val titulo = TextView(this)
        titulo.text = "MP IMPRESSÃO"
        titulo.textSize = 26f

        status = TextView(this)
        status.text = "Impressora não conectada"
        status.textSize = 17f

        val conectar = Button(this)
        conectar.text = "Conectar à MPT-II"
        conectar.setOnClickListener {
            verificarPermissao()
        }

        val teste = Button(this)
        teste.text = "Imprimir teste"
        teste.setOnClickListener {
            imprimirTeste()
        }

        layout.addView(titulo)
        layout.addView(status)
        layout.addView(conectar)
        layout.addView(teste)

        setContentView(layout)
    }

    private fun verificarPermissao() {
        if (Build.VERSION.SDK_INT >= 31 &&
            checkSelfPermission(Manifest.permission.BLUETOOTH_CONNECT)
            != PackageManager.PERMISSION_GRANTED
        ) {
            requestPermissions(
                arrayOf(Manifest.permission.BLUETOOTH_CONNECT), 100
            )
        } else {
            listarImpressoras()
        }
    }

    override fun onRequestPermissionsResult(
        requestCode: Int,
        permissions: Array<out String>,
        grantResults: IntArray
    ) {
        super.onRequestPermissionsResult(
            requestCode, permissions, grantResults
        )

        if (requestCode == 100 &&
            grantResults.isNotEmpty() &&
            grantResults[0] == PackageManager.PERMISSION_GRANTED
        ) {
            listarImpressoras()
        } else {
            status.text = "Permissão Bluetooth não concedida"
        }
    }

    private fun listarImpressoras() {
        try {
            val manager = getSystemService(BLUETOOTH_SERVICE)
                    as BluetoothManager
            val adapter: BluetoothAdapter? = manager.adapter

            if (adapter == null || !adapter.isEnabled) {
                status.text = "Ative o Bluetooth do celular"
                return
            }

            val dispositivos = adapter.bondedDevices.toList()

            if (dispositivos.isEmpty()) {
                status.text = "Nenhuma impressora pareada"
                return
            }

            val nomes = dispositivos.map {
                "${it.name ?: "Dispositivo"} - ${it.address}"
            }.toTypedArray()

            android.app.AlertDialog.Builder(this)
                .setTitle("Escolha sua impressora")
                .setItems(nomes) { _, posicao ->
                    conectar(dispositivos[posicao])
                }
                .show()

        } catch (e: SecurityException) {
            status.text = "Permissão Bluetooth necessária"
        }
    }

    private fun conectar(device: BluetoothDevice) {
        status.text = "Conectando..."

        thread {
            try {
                impressora?.close()

                val socket = device.createRfcommSocketToServiceRecord(
                    bluetoothUuid
                )

                socket.connect()
                impressora = socket

                runOnUiThread {
                    status.text = "Impressora conectada!"
                    Toast.makeText(
                        this, "Conexão realizada",
                        Toast.LENGTH_SHORT
                    ).show()
                }

            } catch (e: Exception) {
                runOnUiThread {
                    status.text = "Não foi possível conectar"
                }
            }
        }
    }

    private fun imprimirTeste() {
        thread {
            try {
                val socket = impressora
                    ?: throw Exception("Impressora não conectada")

                socket.outputStream.write(
                    "MP ESQUINA DO ACAI\n".toByteArray(Charsets.US_ASCII)
                )
                socket.outputStream.write(
                    "TESTE DE IMPRESSAO\n\n\n".toByteArray(Charsets.US_ASCII)
                )
                socket.outputStream.flush()

                runOnUiThread {
                    status.text = "Teste enviado para impressão"
                }

            } catch (e: Exception) {
                runOnUiThread {
                    status.text = "Conecte a impressora primeiro"
                }
            }
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        try {
            impressora?.close()
        } catch (_: Exception) {
        }
    }
}
