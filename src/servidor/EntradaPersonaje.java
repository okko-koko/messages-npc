package servidor;

import java.io.BufferedInputStream;
import java.io.PrintWriter;
import java.net.Socket;
import java.nio.charset.Charset;
import java.util.ArrayList;
import java.util.Map.Entry;

import estaticos.Comandos;
import estaticos.Emu;
import estaticos.Encriptador;
import estaticos.GestorSQL;
import estaticos.GestorSalida;
import estaticos.MundoDofus;
import variables.Casa;
import variables.Cuenta;
import variables.Idiomas;
import variables.Mapa;
import variables.Pelea;
import variables.Pelea.Luchador;
import variables.Personaje;

public class EntradaPersonaje implements Runnable {
	private Comandos _comando;
	private Cuenta _cuenta;
	private Personaje _perso;
	private int ddosnr = 0;
	private String lastpacket = "";
	private BufferedInputStream _in;
	public Thread _thread;
	private PrintWriter _out;
	private Socket _socket;

	public EntradaPersonaje(Socket socket) {
		try {
			_socket = socket;
			_in = new BufferedInputStream((_socket.getInputStream()));
			_out = new PrintWriter(_socket.getOutputStream(), false, Charset.forName("UTF8"));
			_thread = new Thread(this);
			_thread.setDaemon(true);
			_thread.start();
		} catch (Exception e) {
			salir(false);
		}
	}

	public void run() {
		try {
			GestorSalida.ENVIAR_HG_SALUDO_JUEGO_GENERAL(_out, _socket.getInetAddress().getHostAddress());
			byte[] contents = new byte[1024];
			int bytesRead = 0;
			String packet;
			while ((bytesRead = _in.read(contents)) != -1) {
				packet = new String(contents, 0, bytesRead-1, Charset.forName("UTF8")).replace("\r", "\n").replace("\u0000", "\n");
				for (String pkt : packet.split("\n")) {
					String pkts = analizaWPE(pkt, true);
					if (pkts.equals("-1"))
						break;
					System.out.println("<<<< PACKET "+pkt);
					analizar_Packets(pkts, true);
				}
			}
		} catch (Exception e) {
			//Emu.creaLogs(e);
		} finally {
			salir(false);
		}
	}

	public Socket getSock() {
		return _socket;
	}

	public PrintWriter getOut() {
		return _out;
	}

	public void salir(boolean nullea) {
		try {
			ServidorPersonaje.delGestorCliente(this);
			if(_cuenta != null && _cuenta.getEntradaPersonaje() != null){
				_cuenta.desconexion(nullea);
			}
			if (_socket != null) {
				if (!_socket.isClosed()) {
					_socket.close();
					_socket = null;
				}
			}
			if (_in != null) {
				_in.close();
				_in = null;
			}
			if (_out != null) {
				_out.close();
				_out = null;
			}
			if (_thread != null) {
				if (_thread.isAlive()) {
					if (!_thread.isInterrupted()) {
						_thread.interrupt();
						_thread = null;
					}
				}
			}
		} catch(Exception e){};
	}
	
	private String analizaWPE(String packet, boolean original) {
		if (_perso != null) {
			if (!packet.equals("Af") && original) {
				if (_cuenta.claveSeguridad.isEmpty()) {
					paqueteR = 0;
					salir(false);
					return "-1";
				}
				char lastc = packet.charAt(packet.length()-1);
				if ((paqueteR) >= _cuenta.claveSeguridad.length())
					paqueteR = 0;
				char cuent = _cuenta.claveSeguridad.charAt(paqueteR);
				paqueteR+= 1;
				if (lastc != cuent) {
					System.out.println("WPE PRO DETECTED!!!");
					paqueteR = 0;
					salir(false);
					return "-1";
				}
				return packet.substring(0, packet.length()-1);
			}
		}
		return packet;
	}
	
	private int paqueteR = 0;
	public void analizar_Packets (String packet, boolean original) {
		if (_perso != null) {
			if (!_perso.is_primerentro()) {
				_perso.set_primerentro(true);
			}
			if (_perso.cambiarNombre()) {
				Estaticos.cambiarNombre(packet, get_perso(), _out);
				return;
			}
			if (_perso.getPelea() == null && _perso.getHaciendoTrabajo() == null && _perso.getTrueque() == null && _perso.getIntercambio() == null) {
				if (packet.equalsIgnoreCase(lastpacket)) {
					if (ddosnr >= 10) {
						salir(false);
						return;
					}
					ddosnr += 1;
				} else {
					ddosnr = 0;
				}
			}
		} else {
			boolean expl = true;
			switch (packet.charAt(0)) {
			case 'A':// cuenta
				if (!ServidorPersonaje._clientes.contains(this)) {
					ServidorPersonaje._clientes.add(this);
					if (ServidorPersonaje._clientes.size() > ServidorPersonaje._recordJugadores)
						ServidorPersonaje._recordJugadores = ServidorPersonaje._clientes.size();
				}
				expl = false;
				break;
			}
			if (expl) {
				salir(false);
				return;
			}
		}
		if (packet.length() > 1000)
			return;
		lastpacket = packet;
		char estb;
		try {	
			estb = packet.charAt(0);
		} catch(Exception e){
			return;
		}
		switch (estb) {
		case 'A':// cuenta
			analizar_Cuenta(packet);
			break;
		case 'B':// basic
			Estaticos.analizar_Basicos(packet, get_perso(), _out, get_cuenta());
			break;
		case 'C':// conquista
			Estaticos.analizar_Conquista(packet, get_perso(), _out);
			break;
		case 'c':// canal
			Estaticos.analizar_Canal(packet, get_perso());
			break;
		case 'd':// dialogo carteles
			switch (packet.charAt(1)) {
			case 'V':
				GestorSalida.ENVIAR_dV_FINALIZAR_DIALOGO(_out);
			}
			break;
		case 'D':// dialogo
			Estaticos.analizar_Dialogos(packet, get_perso(), _out);
			break;
		case 'E':// intercambio
			Estaticos.analizar_Intercambios(packet, get_perso(), _out, get_cuenta());
			break;
		case 'e':// entorno, ambiente
			Estaticos.analizar_Ambiente(packet, get_perso());
			break;
		case 'F':// amigo
			Estaticos.analizar_Amigos(packet, get_perso(), _out, get_cuenta());
			break;
		case 'f':// pelea
			Estaticos.analizar_Peleas(packet, get_perso(), _out);
			break;
		case 'G':// juego
			Estaticos.analizar_Juego(packet, get_perso(), _out, get_cuenta());
			break;
		case 'g':// gremio
			Estaticos.analizar_Gremio(packet, get_perso(), _out, get_cuenta());
			break;
		case 'h':// casa
			Estaticos.analizar_Casas(packet, get_perso(), _out);
			break;
		case 'i':// enemigo
			Estaticos.analizar_Enemigos(packet, get_perso(), _out, get_cuenta());
			break;
		case 'J':// oficios
			Estaticos.analizar_Oficios(packet, get_perso());
			break;
		case 'K':// casa
			Estaticos.analizar_Claves(packet, get_perso(), _out);
			break;
		case 'O':// objetos
			Estaticos.analizar_Objetos(packet, get_perso(), _out, get_cuenta());
			break;
		case 'P':// grupo
			Estaticos.analizar_Grupo(packet, get_perso(), _out, get_cuenta());
			break;
		case 'Q':// misiones
			Estaticos.analizar_Misiones(packet, get_perso(), _out);
			break;
		case 'p' :
			if (packet.equals("ping"))
				GestorSalida.ENVIAR_pong(_out);
			break;
		case 'q' :
			if (packet.equals("qping"))
				GestorSalida.ENVIAR_qpong(_out);
			break;
		case 'R':// montura
			Estaticos.analizar_Montura(packet, get_perso(), _out, get_cuenta());
			break;
		case 'S':// hechizo
			Estaticos.analizar_Hechizos(packet, get_perso(), _out);
			break;
		case 'T': // tutoriales
			Estaticos.analizar_Tutoriales(packet, get_perso(), _out);
			break;
		case 'W':
			Estaticos.analizar_Areas(packet, get_perso(), _out);
			break;
		case 'z' :
		case 'Z' :
			Estaticos.analizar_DofusOnline(packet, get_perso(), _out);
			break;
		case 'I' :
			GestorSalida.ENVIAR_BN_NADA(_perso);
			break;
		case '#' :
			Estaticos.analizar_Ladder(packet, get_perso(), _out);
			break;
		case 'k' : //KOLISEO
			Estaticos.analizar_Koliseo(packet, get_perso(), _out);
			break;
		case 'r'://objetivosdiarios
			if (_perso != null) {
				_perso.getListaObjetivos(false);
			}
			break;
		case 'j'://antilag
			if (_perso == null)
				return;
			if (packet.contains("true"))
				_perso.antilag = true;
			else
				_perso.antilag = false;
			GestorSalida.ENVIAR_BN_NADA(_perso);
			break;
		case 'l'://objetivosdiarios
			if (_perso != null) {
				int objet = -1;
				try {
					objet = Integer.parseInt(packet.substring(1));
				} catch(Exception e) {
					return;
				}
				_perso.completarObjetivos(objet);
			}
			break;
		case 'x'://descripcion objetivo
			if (_perso != null) {
				int objet = -1;
				try {
					objet = Integer.parseInt(packet.substring(1));
				} catch(Exception e) {
					return;
				}
				_perso.getObjetivo(objet);
			}
			break;
		case 'M':
			if (_perso == null)
				return;
			if (!Estaticos.compruebaTps(_perso))
				break;
			Mapa mapas = _perso.getMapa();
			Casa cacs = MundoDofus.getCasaDentroPorMapa(mapas.getID());
			boolean excepcione2s = false;
			if (_perso.getCuenta().getRango() >= 5) {
				excepcione2s = true;
			}
			if ((cacs == null || cacs.getDueñoID() != _perso.getCuentaID()) && !excepcione2s) {
				GestorSalida.ENVIAR_cs_CHAT_MENSAJE(_perso, Idiomas.getTexto(_perso.getCuenta().idioma, 73), Colores.ROJO);
				break;
			}
			int ancho = _perso.getMapa().getAncho();
			int alto = _perso.getMapa().getAlto();
			int celdax = 0;
			float pos1 = 0;
			float pos2 = 0;
			switch (alto) {
			case 10:
				pos2 = 81;
				break;
			case 13:
				pos2 = (float) 40.5;
				break;
			case 12:
				pos2 = 54;
				break;
			case 14:
				pos2 = 27;
				break;
			case 11:
				pos2 = (float) 67.5;
				break;
			case 15:
				pos2 = (float) 13.5;
				break;
			case 16:
				pos2 = 0;
				break;
			case 17:
				pos2 = (float) -13.5;
				break;
			case 18:
				pos2 = -27;
				break;
				//especial
			case 22:
				pos2 = (float) -67.5;
				break;
			case 23:
				pos2 = -82;
				break;
			}
			switch (ancho) {
			case 8:
				pos1 = 159;
				break;
			case 9:
				pos1 = (float) 132.5;
				break;
			case 10:
				pos1 = 106;
				break;
			case 11:
				pos1 = (float) 79.5;
				break;
			case 12:
				pos1 = 53;
				break;
			case 13:
				pos1 = (float) 26.5;
				break;
			case 14:
				pos1 = 0;
				break;
			case 15:
				pos1 = (float) -26.5;
				break;
			case 16:
				pos1 = -53;
				break;
				//especial
			case 19:
				pos1 = -93;
				break;
			}
			GestorSalida.enviar(_perso, "#bF"+celdax+";"+pos1+";"+pos2+";"+Encriptador.getCeldasLimp(_perso.getMapa()));
			break;
		case 'N'://refrescar en mapa
			if (_perso == null)
				return;
			_perso.teleport(_perso.getMapa().getID(), _perso.getCelda().getID());
			break;
		case 'L'://reiniciar casa
			if (_perso != null) {
				if (_perso.getMapa().getID() == 25047) {
					GestorSalida.enviar(_perso, "#bS");
					break;
				}
				if (!Estaticos.compruebaTps(_perso))
					break;
				Mapa mapa = _perso.getMapa();
				Casa cac = MundoDofus.getCasaDentroPorMapa(mapa.getID());
				boolean excepcione2 = false;
				if (_perso.getCuenta().getRango() >= 5) {
					excepcione2 = true;
				}
				if ((cac == null || cac.getDueñoID() != _perso.getCuentaID()) && !excepcione2) {
					GestorSalida.ENVIAR_cs_CHAT_MENSAJE(_perso, Idiomas.getTexto(_perso.getCuenta().idioma, 73), Colores.ROJO);
					break;
				}
				GestorSalida.ENVIAR_cs_CHAT_MENSAJE(_perso, Idiomas.getTexto(_perso.getCuenta().idioma, 74), Colores.VERDE);
				if (!MundoDofus.mapasSalvar.contains(mapa.getID())) {
					MundoDofus.mapasSalvar.add(mapa.getID());
				}
				mapa._limpieza.clear();
				mapa._personaliza.clear();
				_perso.getCuenta().generadores = 0;
				if (_perso.generador != null)
					if (_perso.generador.isRunning())
						_perso.generador.stop();
				mapa.setMapData(mapa.getMapDataBack());
				for (Personaje px : _perso.getMapa().getPersos()) {
					GestorSalida.enviar(px, "#bh");
					px.teleport(px.getMapa().getID(), px.getCelda().getID());
				}
			}
			break;
		case 'X':
			if (_perso == null)
				return;
			if (!Emu.SistemaHechizo)
				return;
			if (_perso.buffClase == -1) {
				int valor = 0;
				try {
					valor = Integer.parseInt(packet.substring(1));
				} catch(Exception e) {
					return;
				}
				if (valor < 0 || valor > 3)
					return;
				String clase = "";
				switch (valor) {
				case 1:
					clase = "Guerrero";
					break;
				case 2:
					clase = "Sacerdote";
					break;
				case 3:
					clase = "Mago";
					_perso.aprenderHechizo(3700, 1, false, true);
					break;
				}
				_perso._puntosHechizo = 500;
				GestorSalida.ENVIAR_As_STATS_DEL_PJ(_perso);
				GestorSalida.ENVIAR_cs_CHAT_MENSAJE(_perso, "Has elegido la clase <b>"+clase+"</b> y has ganado un poder abrumador!!!", Colores.VERDE);
				_perso.etapa += 1;
				_perso.buffClase = valor;
				if (!_perso.accionesPJ.contains(3))
					_perso.teleport(25047, 384);
			}
			break;
		case 'U'://actualizar hechizos
			if (_perso == null)
				return;
			if (_perso.actualHechizos.equals("STOP") || _perso.buffClase != -1)
				return;
			int mispuntos = GestorSQL.getPuntosCuenta(_perso.getCuentaID());
			if (mispuntos < 140) {
				GestorSalida.ENVIAR_cs_CHAT_MENSAJE(_perso, "Necesitas <b>150 Puntos VIP</b> para poder actualizar la lista, actualmente tienes <b>"+mispuntos+" Puntos VIP</b>", Colores.ROJO);
				return;
			} else {
				if (_perso.yaactualizo == 1) {
					GestorSalida.ENVIAR_cs_CHAT_MENSAJE(_perso, "Tan sólo puedes actualizar los hechizos <b>1 vez por etapa</b>", Colores.ROJO);
					return;
				}
				GestorSalida.ENVIAR_cs_CHAT_MENSAJE(_perso, "Acabas de pagar <b>140 Puntos VIP</b>", Colores.NARANJA);
				GestorSQL.setPuntoCuenta((mispuntos-140), _perso.getCuentaID());
				_perso.yaactualizo = 1;
				_perso.actualHechizos = MundoDofus.getHechizoAprender(_perso.etapa, _perso);
				GestorSalida.enviar(_perso, "#kd"+_perso.actualHechizos+","+_perso.etapa+";"+_perso.yaactualizo);
			}
			break;
		case 'H'://elige hechizo
			if (_perso == null)
				return;
			if (!Emu.SistemaHechizo)
				return;
			int valorel = 0;
			try {
				valorel = Integer.parseInt(packet.substring(1));
			} catch(Exception e) {
				return;
			}
			if (valorel < 0 || valorel > 5)
				return;
			String hechizos = _perso.actualHechizos;
			if (hechizos.equals("") || hechizos.equals("STOP"))
				return;
			ArrayList<Integer> hechi = new ArrayList<Integer>();
			for (String hec : hechizos.split(";")) {
				hechi.add(Integer.parseInt(hec));
			}
			_perso.etapa += 1;
			int hechizoid = hechi.get(valorel-1);
			_perso.aprenderHechizo(hechizoid, 1, false, true);
			if (hechizoid == 693) {
				_perso.aprenderHechizo(696, 1, false, true);
			}
			_perso.yaactualizo = 0;
			_perso.actualHechizos = MundoDofus.getHechizoAprender(_perso.etapa, _perso);
			if (_perso.actualHechizos.equals(""))
				_perso.actualHechizos = "STOP";
			if (!_perso.actualHechizos.equals("STOP"))
				GestorSalida.enviar(_perso, "#kd"+_perso.actualHechizos+","+_perso.etapa+";"+_perso.yaactualizo);
			else
				GestorSalida.enviar(_perso, "#kd"+_perso.actualHechizos);
			break;
		case 't'://descripcion objetivo
			if (_perso != null) {
				Pelea pel = _perso.getPelea();
				if (pel == null)
					return;
				if (pel.LucActual != null && (pel.esperaMove || pel.esperaHechizo)) {
					if (pel.LucActual.getMob() != null || pel.LucActual.getRecau() != null || pel.LucActual.getPrisma() != null || pel.LucActual.esDoble()) {
						pel.intentos += 1;
						int luchadoresactivos = 0;
						Luchador lucx = _perso.getPelea().getLuchadorPorPJ(_perso);
						if (lucx != null) {
							for (Luchador luc : pel.luchadoresDeEquipo(lucx.getParamEquipoAliado())) {
								if (luc == null)
									continue;
								if (luc.esRecaudador() || luc.esDoble() || luc.esPrisma())
									continue;
								if (luc.estaMuerto() || luc.getMob() != null || luc.estaRetirado() || luc.esInvocacion() || luc.statico)
									continue;
								if (luc._desconectado)
									continue;
								luchadoresactivos += 1;
							}
						}
						if (pel.intentos >= luchadoresactivos) {
							pel.intentos = 0;
							pel.esperaMove = false;
							pel.esperaHechizo = false;
						}
					}
				}
				//GestorSalida.ENVIAR_BN_NADA(_perso);
			}
			break;
		case 'm'://pase de batalla
			int itemid = 0;
			try {
				itemid = Integer.parseInt(packet.substring(1));
			} catch(Exception e) {
				return;
			}
			for (Entry<Integer, String> its : MundoDofus.Prestigios.entrySet()) {
				int vali = its.getKey();
				int valores = Integer.parseInt(its.getValue().split(",")[0]);
				if (valores == itemid) {
					if (_perso.Canjeados.contains(vali))
						break;
					int puntos = Integer.parseInt(its.getValue().split(",")[1]);
					if (_perso.PuntosPrestigio < puntos)
						break;
					String tipo = its.getValue().split(",")[2];
					if (tipo.contains("item")) {
						_perso.crearItem(valores, 1);
					} else if (tipo.contains("hechi")) {
						_perso.aprenderHechizo(valores, 1, false, true);
					}
					_perso.Canjeados.add(vali);
					break;
				}
			}
			break;
		default:
			/*if (ddosunknow >= 20) {
				salir(false);
				return;
			}
			ddosunknow += 1;
			 */
			salir(false);
			System.out.println("Packet desconocido: "+packet+" Perso: "+_perso.getNombre());
			break;
		}
	}
	@SuppressWarnings("unused")
	private int ddosunknow = 0;

	private void analizar_Cuenta (String packet) {
		switch (packet.charAt(1)) {
		case 'A':
			Estaticos.cuenta_Crear_Personaje(packet, _out, _cuenta);
			break;
		case 'B':
			int stat = -1;
			int capital =-1;
			try {
				String[] stats = packet.split(";");
				stat = Integer.parseInt(stats[0].substring(2).split("/u000A")[0]);
				try{
					capital = Integer.parseInt(stats[1]);
				}catch(Exception e){
					capital = 1;
				}
				_perso.boostStat(stat, capital);
			} catch (NumberFormatException e) {
				_perso.boostStat(stat);
			}
			break;
		case 'D':
			Estaticos.cuenta_Eliminar_Personaje(packet, _out, _cuenta);
			break;
		case 'f':
			int colaID = 1;
			int posicion = 1;
			GestorSalida.ENVIAR_Af_ABONADOS_POSCOLA(_out, posicion, 1, 1, "" + 1, colaID);
			break;
		case 'g':
			Estaticos.listaRegalos(_out, _cuenta);
			break;
		case 'G':
			Estaticos.cuenta_Entregar_Regalo(packet.substring(2), _out, _cuenta);
		case 'i':
			_cuenta.setClaveCliente(packet.substring(2));
			break;
		case 'L':
			for (Personaje pers : _cuenta.getPersonajes().values()) {
				if (pers.getPelea() != null) {
					_perso = pers;
					_cuenta.setEntradaPersonaje(this);
					pers.Conectarse();
					return;
				}
			}
			String ip = _socket.getInetAddress().getHostAddress();
			if (ServidorPersonaje.ipsBan.containsKey(ip))
				ServidorPersonaje.ipsBan.remove(ip);
			GestorSalida.ENVIAR_ALK_LISTA_DE_PERSONAJES(_out, _cuenta.getPersonajes());
			break;
		case 'S':
			int idPerso = Integer.parseInt(packet.substring(2));
			if (_cuenta.getPersonajes().get(idPerso) != null) {
				if (_cuenta.getEntradaGeneral() != null)
					_cuenta.getEntradaGeneral().salir();
				_cuenta.setEntradaGeneral(null);
				_cuenta.setEntradaPersonaje(_cuenta.getEntradaPersonaje());
				set_perso(_cuenta.getPersonajes().get(idPerso));
				_perso = _cuenta.getEntradaPersonaje().get_perso();
				_perso.primerRefresh = true;
				if (_perso != null) {
					_perso.Conectarse();
					return;
				}
			}
			GestorSalida.ENVIAR_ASE_SELECCION_PERSONAJE_FALLIDA(_out);
			break;
		case 'T':
			try {
				int id = Integer.parseInt(packet.substring(2));
				set_cuenta(ServidorPersonaje.getEsperandoCuenta(id));
				_cuenta = get_cuenta();
				ServidorPersonaje.delEsperandoCuenta(_cuenta);
				if (_cuenta != null) {
					String ip1 = _socket.getInetAddress().getHostAddress();
					_cuenta.setEntradaPersonaje(this);
					if (_cuenta.getEntradaGeneral() != null)
						_cuenta.getEntradaGeneral().salir();
					_cuenta.setEntradaGeneral(null);
					_cuenta.setTempIP(ip1);
					GestorSalida.GAME_SEND_ATTRIBUTE_SUCCESS(_out);
				} else {
					GestorSalida.GAME_SEND_ATTRIBUTE_FAILED(_out);
				}
			} catch (Exception e) {
				Emu.creaLogs(e);
				return;
			}
			break;
		case 'V':
			GestorSalida.ENVIAR_AV_VERSION_REGIONAL(_out);
			break;
		case 'P':
			try {
				GestorSalida.REALM_SEND_REQUIRED_APK(_out);
			} catch (Exception e) {}
			break;
		case 'p':
			char ptc = packet.charAt(2);
			switch (ptc) {
			case 'c':
				_perso.resetearStats();
				int mires = 1;
				int captotal = ((_perso.getNivel()) * 5);
				_perso.setCapital(captotal+mires);
				GestorSalida.ENVIAR_As_STATS_DEL_PJ(_perso);
				break;
			case 's':
				int id = Integer.parseInt(packet.substring(3));
				if (_perso.nerfearHechizo(id)) {
					GestorSalida.ENVIAR_SUK_SUBIR_NIVEL_HECHIZO(_out, id, _perso.getStatsHechizo(id).getNivel());
					GestorSalida.ENVIAR_As_STATS_DEL_PJ(_perso);
				} else {
					GestorSalida.ENVIAR_SUE_SUBIR_NIVEL_HECHIZO_ERROR(_out);
					return;
				}
				break;
			case 'm': //mimibiontes
				Estaticos.creaMimos(_perso, _out, packet);
				break;
			}
			break;
		}
	}

	public Personaje getPersonaje () {
		return get_perso();
	}

	void set_comando(Comandos comando) {
		_comando = comando;
	}

	Comandos get_comando() {
		return _comando;
	}

	void set_cuenta(Cuenta cuenta) {
		_cuenta = cuenta;
	}

	private Cuenta get_cuenta() {
		return _cuenta;
	}

	private void set_perso(Personaje perso) {
		_perso = perso;
	}

	private Personaje get_perso() {
		return _perso;
	}

	public static class AccionDeJuego {
		public int _idUnica;
		public int _accionID;
		public String _packet;
		public String _args;

		public AccionDeJuego(int id, int accionId, String packet) {
			_idUnica = id;
			_accionID = accionId;
			_packet = packet;
		}
	}
}