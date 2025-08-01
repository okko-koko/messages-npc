package servidor;

import java.net.Socket;
import java.text.DateFormat;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.Map;
import java.util.TreeMap;

import estaticos.CentroInfo;
import estaticos.Emu;
import real.TcpServer;
import real.TcpServer.Event;
import real.TcpServer.Listener;
import variables.Cuenta;

public class ServidorPersonaje {
	private static long _tiempoInicio;
	public static int _recordJugadores = 0;
	public static ArrayList<EntradaPersonaje> _clientes = new ArrayList<EntradaPersonaje>();
	private static ArrayList<Cuenta> _esperando = new ArrayList<Cuenta>();
	public static Map<String, Long> connections = new TreeMap<String, Long>();
	public static Map<String, Integer> ipsBan = new TreeMap<String, Integer>();
	private TcpServer ts;

	public ServidorPersonaje() {
		try {
			ts = new TcpServer(Emu.PUERTO_JUEGO);
			ts.addTcpServerListener(new Listener() {
				@Override
				public void socketReceived(Event evt) {
					try {
						Socket socket = evt.getSocket();
						socket.setTcpNoDelay(true);
						String ip = socket.getInetAddress().getHostAddress();
						if (CentroInfo.compararConIPBaneadas(ip)) {
							socket.close();
							return;
						}
						long time = System.currentTimeMillis();
						if (Emu.SoloEntrante) {
							System.out.println("Game IP "+ip);
						}
						if (connections.containsKey(ip)) {
							long time2 = connections.get(ip);
							if (time - time2 > 100) {
								connections.remove(ip);
								connections.put(ip, time2);
							} else {
								if (ipsBan.containsKey(ip)) {
									int timeban = ipsBan.get(ip);
									if (timeban >= 10) {
										System.out.println("IP BANEADA "+ip);
										CentroInfo.agregarIP(ip);
										socket.close();
										return;
									} else {
										ipsBan.remove(ip);
										ipsBan.put(ip, timeban+1);
									}
								} else {
									ipsBan.put(ip, 1);
								}
							}
						} else
							connections.put(ip, time);
						if (!Emu.entraOblig) {
							socket.close();
							return;
						}
						new EntradaPersonaje(socket);
					} catch (Exception ex) {
						ex.printStackTrace();
					}
				} 
			});
			ts.start();
		} catch (Exception e) {
			System.out.println("IOException: " + e.getMessage());
			System.exit(0);
		}
	}

	public void cerrarServidor() {
		ts.stop();
		ts = null;
		ArrayList<EntradaPersonaje> clientes = new ArrayList<EntradaPersonaje>();
		clientes.addAll(_clientes);
		for (EntradaPersonaje EP : clientes) {
			if (EP == null)
				continue;
			EP.salir(true);
		}
	}

	public static void delGestorCliente(EntradaPersonaje entradaPersonaje) {
		if (_clientes.contains(entradaPersonaje))
			_clientes.remove(entradaPersonaje);
	}

	public static synchronized void delEsperandoCuenta(Cuenta cuenta) {
		if (_esperando.contains(cuenta))
			_esperando.remove(cuenta);
	}

	public static synchronized void addEsperandoCuenta(Cuenta cuenta) {
		if (!_esperando.contains(cuenta))
			_esperando.add(cuenta);
	}

	public static synchronized Cuenta getEsperandoCuenta(int id) {
		for (int i = 0; i < _esperando.size(); i++) {
			if ((_esperando.get(i)).getID() == id)
				return _esperando.get(i);
		}
		return null;
	}

	public static ArrayList<EntradaPersonaje> getClientes() {
		return _clientes;
	}

	public static long getTiempoInicio () {
		return _tiempoInicio;
	}

	public static String getTiempoServer () {
		Date actDate = new Date();
		return "BT" + (actDate.getTime() + 3600000);
	}

	public static String getFechaServer () {
		Date actDate = new Date();
		DateFormat fecha = new SimpleDateFormat("dd");
		String dia = Integer.parseInt(fecha.format(actDate)) + "";
		while (dia.length() < 2) {
			dia = "0" + dia;
		}
		fecha = new SimpleDateFormat("MM");
		String mes = (Integer.parseInt(fecha.format(actDate)) - 1) + "";
		while (mes.length() < 2) {
			mes = "0" + mes;
		}
		fecha = new SimpleDateFormat("yyyy");
		String año = (Integer.parseInt(fecha.format(actDate)) - 1370) + "";
		return "BD" + año + "|" + mes + "|" + dia;
	}
}