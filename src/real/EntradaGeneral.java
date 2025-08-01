package real;

import java.io.BufferedInputStream;
import java.io.PrintWriter;
import java.net.Socket;
import java.nio.charset.StandardCharsets;

import estaticos.CentroInfo;
import estaticos.Emu;
import estaticos.GestorSQL;
import estaticos.GestorSalida;
import estaticos.MundoDofus;
import servidor.ServidorPersonaje;
import variables.Cuenta;

public class EntradaGeneral implements Runnable {
	private String _codigoLlave;
	private int _packetNum = 0;
	private String _nombreCuenta;
	private String _idioma;
	private String _clave;
	private Cuenta _cuenta;
	private int pasos = 0;
	private BufferedInputStream _in;
	private Thread _thread;
	public PrintWriter _out;
	public Socket _socketCuenta;

	public EntradaGeneral(Socket socket) {
		try {
			_socketCuenta = socket;
			_in = new BufferedInputStream((_socketCuenta.getInputStream()));
			//_in = new BufferedReader(new InputStreamReader(_socketCuenta.getInputStream(), Charset.forName("UTF8")));
			_out = new PrintWriter(_socketCuenta.getOutputStream(), false, StandardCharsets.UTF_8);
			_thread = new Thread(this);
			_thread.setDaemon(true);
			_thread.start();
		} catch (Exception e) {
			salir();
		} finally {
			if (_thread != null) {
				if (_thread.isAlive())
					_thread.interrupt();
				_thread = null;
			}
		}
	}

	public void salir() {
		try {
			if (_cuenta != null) {
				if (_cuenta.getEntradaGeneral() != null)
					_cuenta.setEntradaGeneral(null);
				GestorSQL.SALVAR_CUENTA(_cuenta);
			}
			if (_socketCuenta != null) {
				if (!_socketCuenta.isClosed()) {
					_socketCuenta.close();
					_socketCuenta = null;
				}
			}
			try {
				if (_in != null) {
					_in.close();
					_in = null;
				}
				if (_out != null) {
					_out.close();
					_out = null;
				}
			} catch (Exception e) {}
			if (_thread != null) {
				if (_thread.isAlive())
					_thread.interrupt();
				_thread = null;
			}
		} catch (Exception e) {
			e.printStackTrace();
		}
	}

	public void run() {
		try {
			GestorSalida.ENVIAR_XML_POLICIA(_out);
			_codigoLlave = GestorSalida.ENVIAR_HC_CODIGO_LLAVE(_out);
			byte[] contents = new byte[1024];
			int bytesRead = 0;
			String packet;
			while ((bytesRead = _in.read(contents)) != -1) {
				packet = new String(contents, 0, bytesRead-1).replace("\r", "\n").replace("\u0000", "\n");
				for (String pkt : packet.split("\n")) {
					_packetNum += 1;
					analizar_Packet_Real(pkt);
					if (_packetNum >= 6) {
						salir();
						break;
					}
				}
			}
		} catch (Exception e) {
			salir();
		} finally {
			salir();
		}
	}

	void analizar_Packet_Real (String packet) {
		switch (_packetNum) {
		case 1:// Version
			if (!packet.equalsIgnoreCase(CentroInfo.CLIENT_VERSION) || pasos != 0) {
				GestorSalida.ENVIAR_AlEv_VERSION_DEL_CLIENTE(_out);
				try {
					salir();
					return;
				} catch (Exception e) {}
			}
			pasos++;
			break;
		case 2:// nombre de cuenta
			if (packet.length() > 30 || pasos != 1) {
				try {
					salir();
					return;
				} catch (Exception e) {}
			}
			pasos++;
			try {
				_nombreCuenta = packet.split(";")[0];
				_idioma = packet.split(";")[1].toLowerCase();
			} catch (Exception e) {
				salir();
				return;
			}
			break;
		case 3:// HashPass
			if (!packet.substring(0, 2).equalsIgnoreCase("#1") || packet.length() >= 250 || pasos != 2) {
				try {
					salir();
					return;
				} catch (Exception e) {}
			}
			_clave = packet;
			boolean existe = false;
			if (Cuenta.cuentaLogin(_nombreCuenta, _clave, _codigoLlave)) {
				existe = true;
			}
			if (existe) {
				_cuenta = MundoDofus.getCuentaPorNombre(_nombreCuenta);
				if (_cuenta.enLinea()) {
					if (_cuenta.getEntradaGeneral() != null) {
						_cuenta.getEntradaGeneral().salir();
					} else if (_cuenta.getEntradaPersonaje() != null) {
						_cuenta.getEntradaPersonaje().salir(true);
					} else {
						GestorSalida.ENVIAR_AlEc_MISMA_CUENTA_CONECTADA(_out);
						return;
					}
				}
				if (Emu.SOLOGM && _cuenta.getRango() < 1)
					return;
				if (_cuenta.estaBaneado()) {
					GestorSalida.ENVIAR_AlEb_CUENTA_BANEADA(_out);
					return;
				}
				String ip = _socketCuenta.getInetAddress().getHostAddress();
				if (CentroInfo.compararConIPBaneadas(ip)) {
					GestorSalida.ENVIAR_AlEb_CUENTA_BANEADA(_out);
					return;
				}
				_cuenta.setTempIP(ip);
				/*if (MundoDofus.cuentasIP(ip) >= Emu.MAX_MULTI_CUENTAS) {
					GestorSalida.REALM_SEND_TOO_MANY_PLAYER_ERROR(_out);
					return;
				}*/
				_cuenta.claveSeguridad = _codigoLlave;
				_cuenta.setEntradaGeneral(this);
				_cuenta.idioma = _idioma;
				GestorSalida.ENVIAR_Ad_Ac_AH_AlK_AQ_INFO_CUENTA_Y_SERVER(_out, _cuenta.getApodo(), (_cuenta.getRango() > 0 ? (1) : (0)), _cuenta.getPregunta());
			} else {
				GestorSalida.ENVIAR_AlEf_LOGIN_ERROR(_out);
			}
			break;
		case 4:
			try {
				if (_cuenta.getEntradaGeneral() == null)
					return;
				GestorSalida.ENVIAR_Af_ABONADOS_POSCOLA(_out, 1, 0, 0, "" + 1, -1);
			} catch (Exception e) {
				GestorSalida.ENVIAR_AlEc_MISMA_CUENTA_CONECTADA(_out);
			}
			break;
		case 5:
			if (_cuenta == null)
				return;
			ServidorPersonaje.addEsperandoCuenta(_cuenta);
			GestorSalida.ENVIAR_AXK_O_AYK_IP_SERVER(_out, _cuenta.getID());
			break;
		default:
			salir();
			break;
		}
	}

	public String get_hashKey() {
		return _codigoLlave;
	}

	public void setClave(String _hashKey) {
		_codigoLlave = _hashKey;
	}

	public void addPacket() {
		_packetNum++;
	}
}