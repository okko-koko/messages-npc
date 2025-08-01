package variables;

import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.io.PrintWriter;
import java.util.ArrayList;
import java.util.Map.Entry;

import javax.swing.Timer;

import estaticos.CentroInfo;
import estaticos.CondicionJugador;
import estaticos.Emu;
import estaticos.Encriptador;
import estaticos.Formulas;
import estaticos.GestorSQL;
import estaticos.GestorSalida;
import estaticos.MundoDofus;
import estaticos.MundoDofus.Area;
import estaticos.MundoDofus.ItemSet;
import estaticos.MundoDofus.SubArea;
import estaticos.MundoDofus.Trueque;
import servidor.Colores;
import servidor.Estaticos;
import variables.Mapa.Cercado;
import variables.MobModelo.GrupoMobs;
import variables.NPCModelo.PreguntaNPC;
import variables.Objeto.ObjetoModelo;
import variables.Oficio.StatsOficio;

public class Accion {
	private int _ID;
	public String _args;
	private String _cond;

	public Accion(int id, String args, String cond) {
		_ID = id;
		_args = args;
		_cond = cond;
	}

	public String getCondiciones () {
		return _cond;
	}

	public void aplicar (Personaje perso, Personaje objetivo, int objUsadoID, int celda) {
		if (perso == null)
			return;
		if (perso.getCuenta().getEntradaPersonaje() == null)
			return;
		if (!_cond.equalsIgnoreCase("") && !_cond.equalsIgnoreCase("-1") && !CondicionJugador.validaCondiciones(perso, _cond)) {
			GestorSalida.ENVIAR_Im_INFORMACION(perso, "119");
			return;
		}
		PrintWriter out = perso.getCuenta().getEntradaPersonaje().getOut();
		if (_ID != 1 && perso.getConversandoCon() != 0) {
			GestorSalida.ENVIAR_DV_FINALIZAR_DIALOGO(perso.getCuenta().getEntradaPersonaje().getOut());
			perso.setConversandoCon(0);
			if (perso.gethablandoNPC() != 0)
				perso.sethablandoNPC(0);
		}
		switch (_ID) {
		case -2:// crear gremio
			try {
				if (perso.estaOcupado())
					return;
				if (perso.getGremio() != null || perso.getMiembroGremio() != null) {
					GestorSalida.ENVIAR_gC_CREAR_PANEL_GREMIO(perso, "Ea");
					return;
				}
				GestorSalida.ENVIAR_gn_CREAR_GREMIO(perso);
			} catch (Exception e) {}
			break;
		case -1:// abrir banco
			try {
				GestorSQL.SALVAR_PERSONAJE(perso, true);
				if (perso.getDeshonor() >= 1) {
					GestorSalida.ENVIAR_Im_INFORMACION(perso, "183");
					return;
				}
				int costo = perso.getCostoAbrirBanco();
				if (costo > 0) {
					long nKamas = perso.getKamas() - costo;
					if (nKamas < 0) {
						GestorSalida.ENVIAR_Im_INFORMACION(perso, "1128;" + costo);
						GestorSalida.ENVIAR_M1_MENSAJE_SERVER(perso, "10", "", "");
						return;
					}
					perso.setKamas(nKamas);
					GestorSalida.ENVIAR_As_STATS_DEL_PJ(perso);
					GestorSalida.ENVIAR_Im_INFORMACION(perso, "020;" + costo);
				}
				GestorSalida.ENVIAR_ECK_PANEL_DE_INTERCAMBIOS(perso, 5, "");
				GestorSalida.ENVIAR_EL_LISTA_OBJETOS_BANCO(perso);
				perso.setOcupado(true);
				perso.setEnBanco(true);
			} catch (Exception e) {}
			break;
		case 590:// Telepor con 2 llaves
			try {
				short newMapID = Short.parseShort(_args.split(",")[0]);
				int newCellID = Integer.parseInt(_args.split(",")[1]);
				int ObjetNeed1 = Integer.parseInt(_args.split(",")[2]);
				int ObjetNeed2 = Integer.parseInt(_args.split(",")[3]);
				if (perso.tieneObjModeloNoEquip(ObjetNeed1, 1) && perso.tieneObjModeloNoEquip(ObjetNeed2, 1)) {
					perso.teleport(newMapID, newCellID);
					perso.removerObjetoPorModYCant(ObjetNeed1, 1);
					perso.removerObjetoPorModYCant(ObjetNeed2, 1);
					GestorSalida.ENVIAR_Ow_PODS_DEL_PJ(perso);
				} else {
					GestorSalida.ENVIAR_cs_CHAT_MENSAJE(perso, "No posees las llaves necesarias.", Colores.ROJO);
				}
			} catch (Exception e) {
				return;
			}
			break;
		case 59 :// canjear sets por fichas
			try {
				int idSet = Integer.parseInt(_args.split(";")[0]);
				int fichas = Integer.parseInt(_args.split(";")[1]);
				ItemSet OS = MundoDofus.getItemSet(idSet);
				if (OS == null) {
					return;
				}
				if (perso.tieneObjModeloNoEquip(1749, fichas)) {
					perso.removerObjetoPorModYCant(1749, fichas);
					for (ObjetoModelo objM : OS.getObjetosModelos()) {
						Objeto obj = objM.crearObjDesdeModelo(1, false);
						if (!objetivo.addObjetoSimilar(obj, true, -1)) {
							MundoDofus.addObjeto(obj, true);
							objetivo.addObjetoPut(obj);
							GestorSalida.ENVIAR_OAKO_APARECER_OBJETO(objetivo, obj);
						}
						GestorSalida.ENVIAR_Im_INFORMACION(perso, "021;1~" + objM.getID());
					}
				} else {
					GestorSalida.ENVIAR_Im_INFORMACION(perso, "14|43");
				}
				GestorSalida.ENVIAR_Ow_PODS_DEL_PJ(objetivo);
			} catch (Exception e) {}
			return;
		case 0:// Teleportar
			try {
				if (perso.getHaciendoTrabajo() != null || perso.getRompiendo() || !perso.usaTP)
					return;
				if (!Estaticos.compruebaTps(perso))
					return;
				int anteriormapa = perso.getMapa().getID();
				short nuevoMapaID = Short.parseShort(_args.split(",", 2)[0]);
				int nuevaCeldaID = Integer.parseInt(_args.split(",", 2)[1]);
				perso.teleport(nuevoMapaID, nuevaCeldaID);
				if (perso.liderMaitre) {
					Timer timer = new Timer(500, new ActionListener(){
						@Override
						public void actionPerformed(ActionEvent e) {
							((Timer)e.getSource()).stop();
							for (Personaje pjx : perso.getGrupo().getPersos()) {
								if (pjx == perso)
									continue;
								if (pjx.getMapa().getID() != anteriormapa) {
									continue;
								}
								pjx.teleport(nuevoMapaID, nuevaCeldaID);
							}
						}
					});
					timer.start();
				}
			} catch (Exception e) {
				return;
			}
			break;
		case 528://mimo
			GestorSalida.enviar(perso, "#Ap");
			break;
		case 1:// hablar NPC
			try {
				if (_args.equalsIgnoreCase("DV")) {
					GestorSalida.ENVIAR_DV_FINALIZAR_DIALOGO(out);
					perso.setConversandoCon(0);
				} else {
					int qID = -1;
					try {
						qID = Integer.parseInt(_args);
					} catch (NumberFormatException e) {}
					PreguntaNPC quest = MundoDofus.getNPCPregunta(qID);
					if (quest == null) {
						GestorSalida.ENVIAR_DV_FINALIZAR_DIALOGO(out);
						perso.setConversandoCon(0);
						return;
					}
					GestorSalida.ENVIAR_DQ_DIALOGO_PREGUNTA(out, quest.stringArgParaDialogo(perso));
				}
			} catch (Exception e) {}
			break;
		case 2: // agrega objetos al azar
			try {
				String quitar = _args.split(";")[0];
				String[] azar = _args.split(";")[1].split("\\|");
				int id = Integer.parseInt(quitar.split(",")[0]);
				int cant = Integer.parseInt(quitar.split(",")[1]);
				if (cant < 0) {
					perso.removerObjetoPorModYCant(id, -cant);
					GestorSalida.ENVIAR_Im_INFORMACION(perso, "022;" + -cant + "~" + id);
				}
				String objetoazar = azar[Formulas.getRandomValor(0, azar.length - 1)];
				int ID = Integer.parseInt(objetoazar.split(",")[0]);
				int cantidad = Integer.parseInt(objetoazar.split(",")[1]);
				boolean enviar = true;
				if (objetoazar.split(",").length > 2)
					enviar = objetoazar.split(",")[2].equals("1");
				if (cantidad > 0) {
					ObjetoModelo OM = MundoDofus.getObjModelo(ID);
					if (OM == null)
						return;
					Objeto obj = OM.crearObjDesdeModelo(cantidad, false);
					if (!perso.addObjetoSimilar(obj, true, -1)) {
						MundoDofus.addObjeto(obj, true);
						perso.addObjetoPut(obj);
						GestorSalida.ENVIAR_OAKO_APARECER_OBJETO(out, obj);
					}
				} else {
					perso.removerObjetoPorModYCant(ID, -cantidad);
				}
				if (perso.enLinea()) {
					if (enviar) {
						if (cantidad >= 0) {
							GestorSalida.ENVIAR_Im_INFORMACION(perso, "021;" + cantidad + "~" + ID);
						} else if (cantidad < 0) {
							GestorSalida.ENVIAR_Im_INFORMACION(perso, "022;" + -cantidad + "~" + ID);
						}
					}
				}
				GestorSalida.ENVIAR_Ow_PODS_DEL_PJ(perso);
			} catch (Exception e) {}
			break;
		case 4:// agregar o quitar Kamas
			try {
				long cant = Integer.parseInt(_args);
				long tempKamas = perso.getKamas();
				long nuevasKamas = tempKamas + cant;
				if (nuevasKamas < 0)
					nuevasKamas = 0;
				perso.setKamas(nuevasKamas);
				if (perso.enLinea())
					GestorSalida.ENVIAR_As_STATS_DEL_PJ(perso);
			} catch (Exception e) {}
			break;
		case 52:
			Objeto objf = MundoDofus.getObjeto(objUsadoID);
			if (objf != null) {
				perso.removerObjetoPorModYCant(objf.getModelo().getID(), 1);
				if (perso.enLinea()) {
					GestorSalida.ENVIAR_Ow_PODS_DEL_PJ(perso);
					GestorSalida.ENVIAR_Im_INFORMACION(perso, "022;" + -1 + "~" + objf.getModelo().getID());
				}
			}
			break;
		case 5:// agregar o quitar objeto
			try {
				int id = Integer.parseInt(_args.split(",")[0]);
				int cant = Integer.parseInt(_args.split(",")[1]);
				boolean send = true;
				if (_args.split(",").length > 2)
					send = _args.split(",")[2].equals("1");
				if (cant > 0) {
					ObjetoModelo OM = MundoDofus.getObjModelo(id);
					if (OM == null)
						return;
					Objeto obj = OM.crearObjDesdeModelo(cant, false);
					if (!perso.addObjetoSimilar(obj, true, -1)) {
						MundoDofus.addObjeto(obj, true);
						perso.addObjetoPut(obj);
						GestorSalida.ENVIAR_OAKO_APARECER_OBJETO(out, obj);
					}
				} else {
					perso.removerObjetoPorModYCant(id, -cant);
				}
				if (perso.enLinea()) {
					GestorSalida.ENVIAR_Ow_PODS_DEL_PJ(perso);
					if (send) {
						if (cant >= 0) {
							GestorSalida.ENVIAR_Im_INFORMACION(perso, "021;" + cant + "~" + id);
						} else if (cant < 0) {
							GestorSalida.ENVIAR_Im_INFORMACION(perso, "022;" + -cant + "~" + id);
						}
					}
				}
				perso.setObjTemporal(id, cant);
			} catch (Exception e) {}
			break;
		case 550:// agregar o quitar objeto
			try {
				int id = Integer.parseInt(_args.split(",")[0]);
				int cant = Integer.parseInt(_args.split(",")[1]);
				boolean send = true;
				if (_args.split(",").length > 2)
					send = _args.split(",")[2].equals("1");
				if (cant > 0) {
					ObjetoModelo OM = MundoDofus.getObjModelo(id);
					if (OM == null)
						return;
					Objeto obj = OM.crearObjDesdeModelo(cant, false);
					if (!perso.addObjetoSimilar(obj, true, -1)) {
						MundoDofus.addObjeto(obj, true);
						perso.addObjetoPut(obj);
						GestorSalida.ENVIAR_OAKO_APARECER_OBJETO(out, obj);
					}
				} else {
					perso.removerObjetoPorModYCant(id, -cant);
				}
				if (perso.enLinea()) {
					GestorSalida.ENVIAR_Ow_PODS_DEL_PJ(perso);
					if (send) {
						if (cant >= 0) {
							GestorSalida.ENVIAR_Im_INFORMACION(perso, "021;" + cant + "~" + id);
						} else if (cant < 0) {
							GestorSalida.ENVIAR_Im_INFORMACION(perso, "022;" + -cant + "~" + id);
						}
					}
				}
				perso.setObjTemporal(id, cant);
			} catch (Exception e) {}
			break;
		case 6:// Aprender un oficio
			try {
				int mID = Integer.parseInt(_args);
				if (MundoDofus.getOficio(mID) == null)
					return;
				if (mID == 2 || mID == 11 || mID == 13 || mID == 14 || mID == 15 || mID == 16 || mID == 17 || mID == 18 || mID == 19 || mID == 20 || mID == 24 || mID == 25 || mID == 26 || mID == 27 || mID == 28 || mID == 31 || mID == 36 || mID == 41 || mID == 56 || mID == 58 || mID == 60 || mID == 65) {
					if (perso.getOficioPorID(mID) != null) {
						GestorSalida.ENVIAR_Im_INFORMACION(perso, "111");
						return;
					}
					perso.aprenderOficio(MundoDofus.getOficio(mID), perso.getStatsOficios().size()+1,true);
					return;
				}
				if (mID == 43 || mID == 44 || mID == 45 || mID == 46 || mID == 47 || mID == 48 || mID == 49 || mID == 50 || mID == 62 || mID == 63 || mID == 64) {
					if (perso.getOficioPorID(mID) != null) {
						GestorSalida.ENVIAR_Im_INFORMACION(perso, "111");
						return;
					}
					perso.aprenderOficio(MundoDofus.getOficio(mID), perso.getStatsOficios().size()+1,true);
					//perso.getOficioPorID(mID).addXP(perso, 234001);// Level 61 directo
					return;
				}
			} catch (Exception e) {}
			break;
		case 7:// retornar al punto de salvada
			if (perso.getPelea() == null)
				perso.retornoPtoSalvadaPocima();
			break;
		case 8:// Agregar un stat
			try {
				int statID = Integer.parseInt(_args.split(",", 2)[0]);
				int cantidad = Integer.parseInt(_args.split(",", 2)[1]);
				int mensajeID = 0;
				switch (statID) {
				case 124:// sabiduria
					if (perso.getScrollSabiduria() >= 500) {
						GestorSalida.ENVIAR_Im1223_MENSAJE_IMBORRABLE(perso, "Llegaste al máximo de scroll en esta característica.");
						return;
					}
					perso.addScrollSabiduria(cantidad);
					mensajeID = 9;
					break;
				case 118:// fuerza
					if (perso.getScrollFuerza() >= 500) {
						GestorSalida.ENVIAR_Im1223_MENSAJE_IMBORRABLE(perso, "Llegaste al máximo de scroll en esta característica.");
						return;
					}
					perso.addScrollFuerza(cantidad);
					mensajeID = 10;
					break;
				case 123:// suerte
					if (perso.getScrollSuerte() >= 500) {
						GestorSalida.ENVIAR_Im1223_MENSAJE_IMBORRABLE(perso, "Llegaste al máximo de scroll en esta característica.");
						return;
					}
					perso.addScrollSuerte(cantidad);
					mensajeID = 11;
					break;
				case 119:// agilidad
					if (perso.getScrollAgilidad() >= 500) {
						GestorSalida.ENVIAR_Im1223_MENSAJE_IMBORRABLE(perso, "Llegaste al máximo de scroll en esta característica.");
						return;
					}
					perso.addScrollAgilidad(cantidad);
					mensajeID = 12;
					break;
				case 125:// vitalidad
					if (perso.getScrollVitalidad() >= 500) {
						GestorSalida.ENVIAR_Im1223_MENSAJE_IMBORRABLE(perso, "Llegaste al máximo de scroll en esta característica.");
						return;
					}
					perso.addScrollVitalidad(cantidad);
					mensajeID = 13;
					break;
				case 126:// inteligencia
					if (perso.getScrollInteligencia() >= 500) {
						GestorSalida.ENVIAR_Im1223_MENSAJE_IMBORRABLE(perso, "Llegaste al máximo de scroll en esta característica.");
						return;
					}
					perso.addScrollInteligencia(cantidad);
					mensajeID = 14;
					break;
				}
				perso.getBaseStats().addUnStat(statID, cantidad);
				GestorSalida.ENVIAR_As_STATS_DEL_PJ(perso);
				if (mensajeID > 0)
					GestorSalida.ENVIAR_Im_INFORMACION(perso, "0" + mensajeID + ";" + cantidad);
			} catch (Exception e) {}
			break;
		case 9:// Aprender un hechizo
			try {
				int sID = Integer.parseInt(_args);
				if (MundoDofus.getHechizo(sID) == null)
					return;
				perso.aprenderHechizo(sID, 1, false, true);
			} catch (Exception e) {}
			break;
		case 10:// Curar
			try {
				int min = Integer.parseInt(_args.split(",", 2)[0]);
				int max = Integer.parseInt(_args.split(",", 2)[1]);
				int val = 0;
				if (max == 0)
					max = min;
				if (min == -1 && max == -1) {
					val = perso.getPDVMAX();
				} else
					val = Formulas.getRandomValor(min, max);
				if (objetivo != null) {
					if (objetivo.getPDV() + val > objetivo.getPDVMAX())
						val = objetivo.getPDVMAX() - objetivo.getPDV();
					objetivo.setPDV(objetivo.getPDV() + val);
					objetivo.agregarEnergia(10000);
					GestorSalida.ENVIAR_As_STATS_DEL_PJ(objetivo);
				} else {
					if (perso.getPDV() + val > perso.getPDVMAX())
						val = perso.getPDVMAX() - perso.getPDV();
					perso.setPDV(perso.getPDV() + val);
					perso.agregarEnergia(10000);
					GestorSalida.ENVIAR_As_STATS_DEL_PJ(perso);
					if (perso.getPelea() != null) {
						GestorSalida.ENVIAR_GTM_INFO_STATS_TODO_LUCHADORES(perso.getPelea(), perso);
					}
				}
			} catch (Exception e) {}
			break;
		case 11:// Definir una alineacion
			try {
				byte nuevaAlin = Byte.parseByte(_args.split(",", 2)[0]);
				boolean remplaza = Integer.parseInt(_args.split(",", 2)[1]) == 1;
				if (perso.getAlineacion() != CentroInfo.ALINEACION_NEUTRAL && !remplaza)
					return;
				perso.modificarAlineamiento(nuevaAlin);
			} catch (Exception e) {}
			break;
		case 12:// Spawn de un grupo de mounstros(lanzar una piedra del alma)
			try {
				/*boolean delObj = _args.split(",")[0].equals("true");
				boolean enArena = _args.split(",")[1].equals("true");
				if (enArena && !perso.getMapa().esArena()) {
					GestorSalida.ENVIAR_Im_INFORMACION(out, "113");
					return;
				}
				PiedraDeAlma piedraAlma = (PiedraDeAlma) MundoDofus.getObjeto(objUsadoID);
				String grupoMobs = piedraAlma.analizarGrupo();
				String condicion = "MiS = " + perso.getID();
				perso.getMapa().addGrupoTimer(true, perso.getCelda().getID(), grupoMobs, condicion);
				if (delObj) {
					perso.borrarObjetoEliminar(objUsadoID, 1, true);
				}*/
			} catch (Exception e) {}
			break;
		case 13: // Resetear caracteristicas
			try {
				perso.resetearStats();
				int mires = 1;
				int captotal = ((perso.getNivel()) * 5);
				perso.setCapital(captotal+mires);
				GestorSalida.ENVIAR_As_STATS_DEL_PJ(perso);
			} catch (Exception e) {}
			break;
		case 14:// Olvidar y recuperar los puntos de un hechizo
			try {
				perso.setOlvidandoHechizo(true);
				GestorSalida.GAME_SEND_FORGETSPELL_INTERFACE('+', perso);
			} catch (Exception e) {}
			break;
		case 15:// Teleportar a una mazmorra con llave
			try {
				short nuevoMapaID = Short.parseShort(_args.split(",")[0]);
				int nuevaCeldaID = Integer.parseInt(_args.split(",")[1]);
				int objNecesario = Integer.parseInt(_args.split(",")[2]);
				int mapaNecesario = Integer.parseInt(_args.split(",")[3]);
				if (objNecesario == 0) {
					perso.teleport(nuevoMapaID, nuevaCeldaID);
					return;
				} else if (objNecesario > 0) {
					if (perso.tieneObjModeloNoEquip(objNecesario, 1)) {
						perso.removerObjetoPorModYCant(objNecesario, 1);
						GestorSalida.ENVIAR_Ow_PODS_DEL_PJ(perso);
						if (mapaNecesario == 0) {
							perso.teleport(nuevoMapaID, nuevaCeldaID);
						} else if (mapaNecesario > 0) {
							if (perso.getMapa().getID() == mapaNecesario) {
								perso.teleport(nuevoMapaID, nuevaCeldaID);
							} else if (perso.getMapa().getID() != mapaNecesario) {
								GestorSalida.ENVIAR_Im_INFORMACION(perso, "113");
							}
						}
						return;
					} else {
						GestorSalida.ENVIAR_Im_INFORMACION(perso, "14|45");
						return;
					}
				}
			} catch (Exception e) {}
			break;
		case 16:// Agregar honor
			if (perso.getAlineacion() != 0) {
				int addHonor = Integer.parseInt(_args);
				perso.addHonor(addHonor);
			}
			break;
		case 60://revivir
			boolean existe = false;
			for (Personaje persox : MundoDofus.getMapa(perso.getMapa().getID()).getPersos()) {
				if (persox.esFantasma() && persox.enLinea() || persox.getGfxID() == 8004) {
					persox.setRevivir();
					GestorSalida.ENVIAR_cs_CHAT_MENSAJE(perso, "Acabas de revivir a <b>+"+persox.getNombre()+"</b>", Colores.VERDE);
					existe = true;
				}
			}
			if (existe) {
				GestorSalida.ENVIAR_cs_CHAT_MENSAJE(perso, "No hay nadie a quién revivir", Colores.ROJO);
			}
			break;
		case 61://resucitar
			if (objetivo != null) {
				if (objetivo.esTumba() && objetivo.enLinea()) {
					objetivo.setFantasma();
					GestorSalida.ENVIAR_cs_CHAT_MENSAJE(perso, "Acabas de liberar a <b>+"+objetivo.getNombre()+"</b>", Colores.VERDE);
				}
			}
			break;
		case 17:// Xp de oficio
			int JobID = Integer.parseInt(_args.split(",")[0]);
			int XpValue = Integer.parseInt(_args.split(",")[1]);
			if (perso.getOficioPorID(JobID) != null) {
				perso.getOficioPorID(JobID).addXP(perso, XpValue);
			}
			GestorSalida.ENVIAR_cs_CHAT_MENSAJE(perso, "Acabas de ganar <b>+"+XpValue+"</b> puntos de experiencia", Colores.VERDE);
			break;
		case 18:
			if (Casa.tieneOtraCasa(perso)) {
				Objeto obj = MundoDofus.getObjeto(objUsadoID);
				if (perso.tieneObjModeloNoEquip(obj.getModelo().getID(), 1)) {
					perso.removerObjetoPorModYCant(obj.getModelo().getID(), 1);
					Casa h = Casa.getCasaDePj(perso);
					if (h == null)
						return;
					perso.teleport((short) h.getMapaIDDentro(), h.getCeldaIDDentro());
				}
			}
			break;
		case 19:// Teleport a la casa del gremio (abrir desde el panel de gremio)
			GestorSalida.GAME_SEND_GUILDHOUSE_PACKET(perso);
			break;
		case 20:// + Puntos de hechizo
			int pts = Integer.parseInt(_args);
			if (pts < 1)
				return;
			perso.addPuntosHechizos(pts);
			GestorSalida.ENVIAR_cs_CHAT_MENSAJE(perso, "Acabas de ganar <b>+"+pts+"</b> punto/s de hechizo", Colores.VERDE);
			GestorSalida.ENVIAR_As_STATS_DEL_PJ(perso);
			break;
		case 21:// + Energia
			int energia = Integer.parseInt(_args);
			if (energia < 1)
				return;
			perso.agregarEnergia(energia);
			GestorSalida.ENVIAR_As_STATS_DEL_PJ(perso);
			break;
		case 22:// + Xp
			int expAgregar = Short.parseShort(_args.split(",")[0]);
			int expAgregarmax = Integer.parseInt(_args.split(",")[1]);
			long expAgregarf = Formulas.getRandomValor(expAgregar, expAgregarmax);
			if (expAgregarf < 1)
				return;
			perso.addExp(expAgregarf, false);
			GestorSalida.ENVIAR_As_STATS_DEL_PJ(perso);
			GestorSalida.ENVIAR_cs_CHAT_MENSAJE(perso, "Acabas de ganar <b>+"+expAgregarf+"</b> puntos de experiencia", Colores.VERDE);
			break;
		case 23:// Olvidar oficio
			int oficio = Integer.parseInt(_args);
			if (oficio < 1)
				return;
			StatsOficio statsOficio = perso.getOficioPorID(oficio);
			if (statsOficio == null)
				return;
			int pos = statsOficio.getPosicion();
			perso.olvidarOficio(pos);
			GestorSalida.ENVIAR_JR_OLVIDAR_OFICIO(perso, oficio);
			GestorSQL.SALVAR_PERSONAJE(perso, false);
			break;
		case 24:// te da otro gfx
			int gfxID = Integer.parseInt(_args);
			if (gfxID < 0)
				return;
			perso.setGfxID(gfxID);
			GestorSalida.ENVIAR_GM_BORRAR_PJ_A_TODOS(perso.getMapa(), perso.getID());
			GestorSalida.ENVIAR_GM_AGREGAR_PJ_A_TODOS(perso.getMapa(), perso);
			break;
		case 25:// regresar al gfx original
			int gfxOriginal = perso.getClase(true) * 10 + perso.getSexo();
			perso.setGfxID(gfxOriginal);
			GestorSalida.ENVIAR_GM_BORRAR_PJ_A_TODOS(perso.getMapa(), perso.getID());
			GestorSalida.ENVIAR_GM_AGREGAR_PJ_A_TODOS(perso.getMapa(), perso);
			break;
		case 26:// Teleportar al cercado del gremio
			GestorSalida.GAME_SEND_GUILDENCLO_PACKET(perso);
			break;
		case 62:// telepot especial cuatro gemas
			try {
				short nuevoMapaID = Short.parseShort(_args.split(",", 2)[0]);
				int nuevaCeldaID = Integer.parseInt(_args.split(",", 2)[1]);
				if (perso.tieneObjModeloNoEquip(300030, 1) && perso.tieneObjModeloNoEquip(300040, 1) && perso.tieneObjModeloNoEquip(300050, 1) && perso.tieneObjModeloNoEquip(300060, 1)){
					perso.teleport(nuevoMapaID, nuevaCeldaID);
					perso.removerObjetoPorModYCant(300030, 1);
					perso.removerObjetoPorModYCant(300040, 1);
					perso.removerObjetoPorModYCant(300050, 1);
					perso.removerObjetoPorModYCant(300060, 1);
				} else {
					GestorSalida.ENVIAR_Im1223_MENSAJE_IMBORRABLE(perso, "No tienes las cuatro Gemas Elementales");
					break;
				}
			} catch (Exception e) {
				break;
			}
			break;	
		case 610:// telepot especial
			try {
				short nuevoMapaID = Short.parseShort(_args.split(",", 4)[0]);
				int nuevaCeldaID = Integer.parseInt(_args.split(",", 4)[1]);
				int objR = Integer.parseInt(_args.split(",", 4)[2]);
				int objD = Integer.parseInt(_args.split(",", 4)[3]);
				if (perso.tieneObjModeloNoEquip(objR, 1)){
					perso.teleport(nuevoMapaID, nuevaCeldaID);
					perso.removerObjetoPorModYCant(objR, 1);
					Objeto nuevoObj = MundoDofus.getObjModelo(objD).crearObjDesdeModelo(1, false);
					if (!perso.addObjetoSimilar(nuevoObj, true, -1)) {
						MundoDofus.addObjeto(nuevoObj, true);
						perso.addObjetoPut(nuevoObj);
						GestorSalida.ENVIAR_OAKO_APARECER_OBJETO(out, nuevoObj);
					}
				} else {
					GestorSalida.ENVIAR_Im1223_MENSAJE_IMBORRABLE(perso, "No tienes el objeto necesario");
					break;
				}
			} catch (Exception e) {
				break;
			}
			break;		
		case 600:// Pelea con 2 llaves
			try {
				int ObjetNeed1 = Integer.parseInt(_args.split("@")[0]);
				int ObjetNeed2 = Integer.parseInt(_args.split("@")[1]);
				if (perso.tieneObjModeloNoEquip(ObjetNeed1, 1) && perso.tieneObjModeloNoEquip(ObjetNeed2, 1)) {
					perso.removerObjetoPorModYCant(ObjetNeed1, 1);
					perso.removerObjetoPorModYCant(ObjetNeed2, 1);
					GestorSalida.ENVIAR_Ow_PODS_DEL_PJ(perso);
					String mobs = _args.split("@")[2];
					String ValidMobGroup1 = "";				
					for (String MobAndLevel : mobs.split("\\|")) {
						int monsterID = -1;
						int monsterLevel = -1;
						String[] MobOrLevel = MobAndLevel.split(",");
						monsterID = Integer.parseInt(MobOrLevel[0]);
						monsterLevel = Integer.parseInt(MobOrLevel[1]);
						if (MundoDofus.getMobModelo(monsterID) == null || MundoDofus.getMobModelo(monsterID).getGradoPorNivel(monsterLevel) == null) {
							System.out.println("MobGrupo invalido mobID:" + monsterID + " mobNivel:" + monsterLevel);
							continue;
						}
						ValidMobGroup1 += monsterID + "," + monsterLevel + "," + monsterLevel + ";";
					}
					if (ValidMobGroup1.isEmpty())
						return;
					GrupoMobs group = new GrupoMobs(perso.getMapa()._sigIDMapaInfo, perso.getCelda().getID(), ValidMobGroup1);
					perso.getMapa().iniciarPeleaVSMobs(perso, group);
				} else {
					GestorSalida.ENVIAR_cs_CHAT_MENSAJE(perso, "No posees las llaves necesarias", Colores.ROJO);
				}
			} catch (Exception e) {
				e.printStackTrace();
			}
			break;
		case 27:// lanza una pelea contra un determinado mob
			try {
				String mobGrupo = "";
				for (String mobYNivel : _args.split("\\|")) {
					int mobID = -1;
					int mobNivel = -1;
					String[] mobONivel = mobYNivel.split(",");
					mobID = Integer.parseInt(mobONivel[0]);
					mobNivel = Integer.parseInt(mobONivel[1]);
					if (MundoDofus.getMobModelo(mobID) == null || MundoDofus.getMobModelo(mobID).getGradoPorNivel(mobNivel) == null) {
						System.out.println("MobGrupo invalido mobID:" + mobID + " mobNivel:" + mobNivel);
						continue;
					}
					mobGrupo += mobID + "," + mobNivel + "," + mobNivel + ";";
				}
				if (mobGrupo.isEmpty())
					return;
				GrupoMobs grupo = new GrupoMobs(perso.getMapa()._sigIDMapaInfo, perso.getCelda().getID(), mobGrupo);
				perso.getMapa().iniciarPeleaVSMobs(perso, grupo);
			} catch (Exception e) {}
			break;
		case 28: // subir / baja montura
			try {
				if (perso.getMontura() != null) {
					if (perso.getMontura().esMontable() == 1)
						perso.subirBajarMontura();
					else
						GestorSalida.ENVIAR_Im_INFORMACION(perso, "1176");
				} else
					GestorSalida.ENVIAR_Im_INFORMACION(perso, "MOUNT_NO_EQUIP");
			} catch (Exception e) {}
			break;
		case 29: // puntos de sala de entrenamiento
			try {
				int mapa = perso.getMapa().getID();
				switch (mapa) {
				case 13105:
					if (perso.getBaseStats().getEfecto(118) < 21)
						perso.getBaseStats().addUnStat(118, 1);
					break;
				case 13125:
					if (perso.getBaseStats().getEfecto(126) < 21)
						perso.getBaseStats().addUnStat(126, 1);
					break;
				case 13145:
					if (perso.getBaseStats().getEfecto(119) < 21)
						perso.getBaseStats().addUnStat(119, 1);
					break;
				case 13165:
					if (perso.getBaseStats().getEfecto(123) < 21)
						perso.getBaseStats().addUnStat(123, 1);
					break;
				case 13110:
					if (perso.getBaseStats().getEfecto(118) < 41)
						perso.getBaseStats().addUnStat(118, 1);
					break;
				case 13130:
					if (perso.getBaseStats().getEfecto(126) < 41)
						perso.getBaseStats().addUnStat(126, 1);
					break;
				case 13150:
					if (perso.getBaseStats().getEfecto(119) < 41)
						perso.getBaseStats().addUnStat(119, 1);
					break;
				case 13170:
					if (perso.getBaseStats().getEfecto(123) < 41)
						perso.getBaseStats().addUnStat(123, 1);
					break;
				case 13115:
					if (perso.getBaseStats().getEfecto(118) < 81)
						perso.getBaseStats().addUnStat(118, 1);
					break;
				case 13135:
					if (perso.getBaseStats().getEfecto(126) < 81)
						perso.getBaseStats().addUnStat(126, 1);
					break;
				case 13155:
					if (perso.getBaseStats().getEfecto(119) < 81)
						perso.getBaseStats().addUnStat(119, 1);
					break;
				case 13175:
					if (perso.getBaseStats().getEfecto(123) < 81)
						perso.getBaseStats().addUnStat(123, 1);
					break;
				case 13120:
					if (perso.getBaseStats().getEfecto(118) < 101)
						perso.getBaseStats().addUnStat(118, 1);
					break;
				case 13140:
					if (perso.getBaseStats().getEfecto(126) < 101)
						perso.getBaseStats().addUnStat(126, 1);
					break;
				case 13160:
					if (perso.getBaseStats().getEfecto(119) < 101)
						perso.getBaseStats().addUnStat(119, 1);
					break;
				case 13180:
					if (perso.getBaseStats().getEfecto(123) < 101)
						perso.getBaseStats().addUnStat(123, 1);
					break;
				}
				perso.teleport((short) 6954, 268);
			} catch (Exception e) {}
			break;
		case 30: // refrescar mobs
			if ((System.currentTimeMillis() - perso._tiempoRefrescaMobs) < 3000 || perso.getPelea() != null) {
				GestorSalida.ENVIAR_Im1223_MENSAJE_IMBORRABLE(perso, Idiomas.getTexto(perso.getCuenta().idioma, 43));
				return;
			}
			perso._tiempoRefrescaMobs = System.currentTimeMillis();
			if (!perso.tieneObjModeloNoEquip(8478, 1))
				return;
			perso.removerObjetoPorModYCant(8478, 1);
			perso.getMapa().refrescarGrupoMobs(null);
			break;
		case 428:
			/*if (perso._resets > 2) {
				GestorSalida.ENVIAR_cs_CHAT_MENSAJE(perso, "El máximo de R actualmente es 3", Colores.ROJO); 
				return;
			}
			if (perso.getNivel() < Emu.MAX_NIVEL) {
				GestorSalida.ENVIAR_cs_CHAT_MENSAJE(perso, "Necesitas ser nivel "+Emu.MAX_NIVEL+" para evolucionar", Colores.ROJO); 
				return;
			}
			if (perso._resets == 0) {
				if (perso.getKamas() < 100000) {
					GestorSalida.ENVIAR_cs_CHAT_MENSAJE(perso, "Necesitas <b>100.000 Kamas</b> para evolucionar", Colores.ROJO); 
					return;
				}
			} else if (perso._resets == 1) {
				if (perso.getKamas() < 300000) {
					GestorSalida.ENVIAR_cs_CHAT_MENSAJE(perso, "Necesitas <b>300.000 Kamas</b> para evolucionar", Colores.ROJO); 
					return;
				}
			} else if (perso._resets == 2) {
				if (perso.getKamas() < 500000) {
					GestorSalida.ENVIAR_cs_CHAT_MENSAJE(perso, "Necesitas <b>500.000 Kamas</b> para evolucionar", Colores.ROJO); 
					return;
				}
			} else
				return;
			if (perso._resets == 0) {
				if (perso.getObjPosicion(21) != null) {
					perso.deleteobjBoost(21);
					perso.objBoost(50256);
				} else {
					perso.objBoost(50256);
				}
				perso.setKamas(perso.getKamas() - 100000);
			} else if (perso._resets == 1) {
				if (perso.getObjPosicion(21) != null) {
					perso.deleteobjBoost(21);
					perso.objBoost(50257);
				} else {
					perso.objBoost(50257);
				}
				perso.setKamas(perso.getKamas() - 300000);
				Misiones.addListaMisiones(11040, perso, false);
			} else if (perso._resets == 2) {
				if (perso.getObjPosicion(21) != null) {
					perso.deleteobjBoost(21);
					perso.objBoost(50258);
				} else {
					perso.objBoost(50258);
				}
				perso.setKamas(perso.getKamas() - 500000);
			}
			perso._resets += 1;
			perso.resetearStats();
			perso.setCapital(0);
			perso.setPtosHechizos(0);
			if (perso.getNivel() >= Emu.NIVEL_PA1)
				perso.getBaseStats().addUnStat(111, -Emu.CANTIDAD_PA1);
			if (perso.getNivel() >= Emu.NIVEL_PM1)
				perso.getBaseStats().addUnStat(128, -Emu.CANTIDAD_PM1);
			perso.setNivel(1);
			perso.setExperiencia(MundoDofus.getExpNivel(Emu.INICIAR_NIVEL)._personaje);
			if (!Emu.SistemaHechizo) {
				perso.setHechizos(CentroInfo.getHechizosIniciales(perso.getClase(true)));
				perso._lugaresHechizos = CentroInfo.getLugaresHechizosIniciales(perso.getClase(true));
			}
			perso.deformar();
			while (perso.getNivel() < Emu.INICIAR_NIVEL) {
				if (perso.getNivel() >= Emu.MAX_NIVEL)
					break;
				perso.subirNivel(false, false);
			}
			if (perso.getStatsOficios().size() > 0) {
				ArrayList<StatsOficio> listaStatOficios = new ArrayList<StatsOficio>();
				listaStatOficios.addAll(perso.getStatsOficios().values());
				StringBuilder packet = new StringBuilder("JS");
				StringBuilder packet2 = new StringBuilder("JX");
				StringBuilder packet3 = new StringBuilder("");
				for (StatsOficio sm : listaStatOficios) {
					packet.append(sm.analizarTrabajolOficio());
					packet2.append("|" + sm.getOficio().getID() + ";" + sm.getNivel() + ";" + sm.getXpString(";") + ";");
					packet3.append("JO" + sm.getPosicion() + "|" + sm.getOpcionBin() + "|" + sm.getSlotsPublico()+""+(char) 0x00);
				}
				StringBuilder finals = new StringBuilder(packet+""+((char) 0x00)+""+packet2+""+((char) 0x00)+""+packet3);
				Objeto obj = perso.getObjPosicion(1);
				if (obj != null) {
					for (StatsOficio statOficio : listaStatOficios) {
						Oficio oficio1 = statOficio.getOficio();
						if (oficio1.herramientaValida(obj.getModelo().getID())) {
							//GestorSalida.ENVIAR_OT_OBJETO_HERRAMIENTA(out, oficio.getID());
							String strOficioPub = CentroInfo.trabajosOficioTaller(oficio1.getID());
							perso._stringOficiosPublicos = strOficioPub;
							finals.append("OT"+ oficio1.getID());
							break;
						}
					}
				}
				GestorSalida.enviar(perso, finals.toString());
			}
			GestorSalida.ENVIAR_GM_REFRESCAR_PJ_EN_MAPA(perso.getMapa(), perso);
			GestorSalida.ENVIAR_ASK_PERSONAJE_SELECCIONADO(perso.getCuenta().getEntradaPersonaje().getOut(), perso);
			GestorSalida.ENVIAR_SL_LISTA_HECHIZOS(perso);
			GestorSalida.ENVIAR_As_STATS_DEL_PJ(perso);
			if (perso._resets == 1) {
				Misiones.addListaMisiones(10514, perso, true);
			} else if (perso._resets == 2) {
				Misiones.addListaMisiones(10520, perso, true);
			} else if (perso._resets == 3) {
				Misiones.addListaMisiones(10529, perso, true);
			}
			Timer timer = new Timer(500, new ActionListener(){
				@Override
				public void actionPerformed(ActionEvent e) {
					((Timer)e.getSource()).stop();
					Estaticos.desequiparTodo(perso, perso.getCuenta().getEntradaPersonaje().getOut());
				}
			});
			timer.start();*/
			break;
		case 31:// cambiar clase
			try {
				if (perso.getEncarnacion() != null)
					break;
				int clase = Integer.parseInt(_args);
				if (clase == perso.getClase(true)) {
					GestorSalida.ENVIAR_cs_CHAT_MENSAJE(perso, "Usted ya pertenece a esta clase.", Colores.ROJO); 
					break;
				}
				perso.setClase(clase);
				perso.resetearStats();
				perso.setCapital(0);
				if (perso.getNivel() >= Emu.NIVEL_PA1)
					perso.getBaseStats().addUnStat(111, -Emu.CANTIDAD_PA1);
				if (perso.getNivel() >= Emu.NIVEL_PM1)
					perso.getBaseStats().addUnStat(128, -Emu.CANTIDAD_PM1);
				perso.setNivel(1);
				if (!Emu.SistemaHechizo) {
					perso.setHechizos(CentroInfo.getHechizosIniciales(clase));
					perso._lugaresHechizos = CentroInfo.getLugaresHechizosIniciales(clase);
				}
				perso.setExperiencia(MundoDofus.getExpNivel(Emu.INICIAR_NIVEL)._personaje);
				perso.deformar();
				while (perso.getNivel() < Emu.INICIAR_NIVEL) {
					if (perso.getNivel() >= Emu.MAX_NIVEL)
						break;
					perso.subirNivel(false, false);
				}
				Estaticos.desequiparTodo(perso, perso.getCuenta().getEntradaPersonaje().getOut());
				GestorSalida.ENVIAR_GM_REFRESCAR_PJ_EN_MAPA(perso.getMapa(), perso);
				GestorSalida.ENVIAR_ASK_PERSONAJE_SELECCIONADO(out, perso);
				GestorSalida.ENVIAR_SL_LISTA_HECHIZOS(perso);
				GestorSQL.CAMBIAR_SEXO_CLASE(perso);
				GestorSalida.ENVIAR_As_STATS_DEL_PJ(perso);
			} catch (Exception e) {}
			break;
		case 422://desafio diario
			if (perso.acaboMision(1)) {
				GestorSalida.ENVIAR_cs_CHAT_MENSAJE(perso, "Ya completaste el Desafío Diario de hoy, vuelve mañana", Colores.ROJO); 
			} else {
				perso.teleport(30063, 378);
			}
			break;
		case 32: // cambiar sexo
			try {
				perso.cambiarSexo();
				Thread.sleep(300);
				perso.deformar();
				GestorSalida.ENVIAR_GM_REFRESCAR_PJ_EN_MAPA(perso.getMapa(), perso);
				GestorSQL.CAMBIAR_SEXO_CLASE(perso);
			} catch (Exception e) {}
			break;
		case 33: // caramelo boost
			int objBoost = Integer.parseInt(_args);
			perso.objBoost(objBoost);
			break;
		case 34:// perfecciona un objeto
			int posAMover = Integer.parseInt(_args);
			Objeto objetoPos = perso.getObjPosicion(posAMover);
			if (objetoPos != null) {
				String maxStats = ObjetoModelo.generarStatsModeloDB(objetoPos.getModelo().getStringStatsObj(), true);
				objetoPos.clearTodo();
				objetoPos.convertirStringAStats(maxStats);
				perso.borrarObjetoEliminar(objUsadoID, 1, true);
				GestorSalida.ENVIAR_OCK_ACTUALIZA_OBJETO(out, objetoPos);
				GestorSQL.SALVAR_OBJETO(objetoPos);
				GestorSalida.ENVIAR_As_STATS_DEL_PJ(perso);
			} else {
				GestorSalida.ENVIAR_Im1223_MENSAJE_IMBORRABLE(perso, "No se encontró un objeto en dicha posición.");
			}
			break;
		case 35:// pescar Kuakua
			try {
				int kamasApostar = Integer.parseInt(_args);
				long tempKamas = perso.getKamas();
				if (tempKamas < kamasApostar) {
					GestorSalida.ENVIAR_Im_INFORMACION(perso, "182");
					break;
				}
				perso.setKamas(tempKamas - kamasApostar);
				GestorSalida.ENVIAR_As_STATS_DEL_PJ(perso);
				perso.setPescarKuakua(true);
			} catch (Exception e) {}
			break;
		case 158://libros
			try {
				String libro = _args;
				GestorSalida.ENVIAR_ACCION_dCK(perso, libro);
			} catch (Exception e) {}
			break;
		case 36:// precio por tutorial
			try {
				long precio = Integer.parseInt(_args.split(";")[0]);
				int tutorial = Integer.parseInt(_args.split(";")[1]);
				if (tutorial == 30) {
					int aleatorio = Formulas.getRandomValor(1, 200);
					if (aleatorio == 100)
						tutorial = 31;
				}
				Tutorial tuto = MundoDofus.getTutorial(tutorial);
				if (tuto == null)
					break;
				if (perso.getKamas() >= precio) {
					if (precio != 0) {
						perso.setKamas(perso.getKamas() - precio);
						GestorSalida.ENVIAR_Im_INFORMACION(perso, "046;" + precio);
					}
					try {
						tuto.getInicio().aplicar(perso, null, -1, -1);
					} catch (Exception e) {}
					GestorSalida.enviar(perso, "TC" + tutorial + "|7001010000");
					perso.setTutorial(tuto);
					perso.setOcupado(true);
					break;
				} else {
					GestorSalida.ENVIAR_Im_INFORMACION(perso, "182");
					break;
				}
			} catch (Exception e) {}
			break;
		case 37:// dar un objeto al azar, por un objeto necesario
			try {
				String[] strs = _args.split("\\|");
				String[] strs2 = strs[1].split(",");
				int objNecesario = Integer.parseInt(strs[0]);
				if (perso.tieneObjModeloNoEquip(objNecesario, 1)) {
					perso.removerObjetoPorModYCant(objNecesario, 1);
					int objNuevo = Integer.parseInt(strs2[Formulas.getRandomValor(0, strs2.length - 1)]);
					Objeto nuevoObj = MundoDofus.getObjModelo(objNuevo).crearObjDesdeModelo(1, false);
					if (!perso.addObjetoSimilar(nuevoObj, true, -1)) {
						MundoDofus.addObjeto(nuevoObj, true);
						perso.addObjetoPut(nuevoObj);
						GestorSalida.ENVIAR_OAKO_APARECER_OBJETO(out, nuevoObj);
					}
					GestorSalida.ENVIAR_Im_INFORMACION(perso, "022;" + 1 + "~" + objNecesario);
					GestorSalida.ENVIAR_Im_INFORMACION(perso, "021;" + 1 + "~" + objNuevo);
				} else {
					GestorSalida.ENVIAR_Im_INFORMACION(perso, "134|43");
				}
			} catch (Exception e) {}
			break;
		case 38:// trasladar de un lado a otro a un pj
			try {
				int nuevaCelda = Integer.parseInt(_args);
				Mapa mapa = perso.getMapa();
				GestorSalida.ENVIAR_GM_BORRAR_PJ_A_TODOS(mapa, perso.getID());
				perso.setCelda(mapa.getCelda(nuevaCelda));
				GestorSalida.ENVIAR_GM_AGREGAR_PJ_A_TODOS(perso.getMapa(), perso);

				if (mapa.getID() == 6863) {
					GestorSalida.enviar(perso, "cMK|-1|For Inkas|Pásatelo bien!!!|");
				}
			} catch (Exception e) {}
			break;
		case 39:// ganar ruleta jalato
			try {
				NPCModelo npcModelo = MundoDofus.getNPCModelo(408);
				perso.setKamas(perso.getKamas() + npcModelo.getKamas());
				GestorSalida.ENVIAR_As_STATS_DEL_PJ(perso);
				npcModelo.setKamas(100000);
			} catch (Exception e) {}
			break;
		case 40:// paga al npc de jalato
			try {
				NPCModelo npcModelo = MundoDofus.getNPCModelo(408);
				npcModelo.setKamas(npcModelo.getKamas() + 5000);
			} catch (Exception e) {}
			break;
		case 41:// realizar pelea dopeul
			try {
				String mobGrupo = "";
				int mobID = Integer.parseInt(_args);
				int mobNivel = (((perso.getNivel() - 1) / 20) + 1) * 20;
				if (MundoDofus.getMobModelo(mobID) == null || MundoDofus.getMobModelo(mobID).getGradoPorNivel(mobNivel) == null) {
					System.out.println("MobGrupo invalido mobID:" + mobID + " mobNivel:" + mobNivel);
					break;
				}
				mobGrupo += mobID + "," + mobNivel + "," + mobNivel + ";";
				GrupoMobs grupo = new GrupoMobs(perso.getMapa()._sigIDMapaInfo, perso.getCelda().getID(), mobGrupo);
				perso.getMapa().iniciarPeleaVSDopeul(perso, grupo);
			} catch (Exception e) {}
			break;
		case 50:// Agresion Mision
			if (perso.getAlineacion() == 0) {
				GestorSalida.ENVIAR_cs_CHAT_MENSAJE(perso, "Necesitas una alineación para poder pedir una misión.", Colores.ROJO);
				break;
			}
			if (MundoDofus.misionesPvP.containsKey(perso.getID())) {
				GestorSalida.ENVIAR_cs_CHAT_MENSAJE(perso, "Ya tienes una misión activa, acábala antes de pedir otra.", Colores.ROJO);
				break;
			}
			if (MundoDofus.misionesPvP.containsValue(perso.getID())) {
				GestorSalida.ENVIAR_cs_CHAT_MENSAJE(perso, "No puedes pedir una misión ahora porque hay alguien que te tiene como objetivo.", Colores.ROJO);
				break;
			}
			Personaje tempP = null;
			ArrayList<Personaje> victimas = new ArrayList<Personaje>();
			for (Personaje victima : MundoDofus.getPJsEnLinea()) {
				if (victima == null || victima == perso)
					continue;
				if (victima.getAlineacion() == perso.getAlineacion() || victima.estaOcupado() || victima.getAlineacion() == 0 || victima.getIntercambiandoCon() > 0 || victima.getIntercambio() != null || !victima.mostrarAlas() || victima.getHaciendoTrabajo() != null || victima.getPelea() != null || victima.isOnAction())
					continue;
				if (perso.personajesDeMisiones.contains(victima.getID())|| victima.personajesDeMisiones.contains(perso.getID()))
					continue;
				if (!victima.mostrarAlas())
					continue;
				if (MundoDofus.misionesPvP.containsKey(victima.getID()) || MundoDofus.misionesPvP.containsValue(victima.getID()))
					continue;
				if (victima.getCuenta().getRango() > 0)
					continue;
				if (victima.getCuenta().getActualIP().compareTo(perso.getCuenta().getActualIP()) == 0)
					continue;
				if (victima._resets != perso._resets)
					continue;
				if (((perso.getNivel() + 110) >= victima.getNivel()) && ((perso.getNivel() - 110) <= victima.getNivel())) {
					victimas.add(victima);
				}
			}
			if (victimas.size() == 0) {
				GestorSalida.ENVIAR_cs_CHAT_MENSAJE(perso, "<b>[Thomas Sacre]</b> No hemos encontrado un objetivo a tu altura. Porfavor vuelve más tarde.", Colores.ROJO);
				break;
			}
			tempP = victimas.get(Formulas.getRandomValor(0, victimas.size() - 1));
			String nombreVict = tempP.getNombre();
			MundoDofus.misionesPvP.put(perso.getID(), tempP.getID());
			perso.personajesDeMisiones.add(tempP.getID());
			tempP.personajesDeMisiones.add(perso.getID());//952 274
			String mipj = "<a href='asfunction:onHref,ShowPlayerPopupMenu,"+perso.getNombre()+"'>"+perso.getNombre()+"</a>";
			String enemigo = "<a href='asfunction:onHref,ShowPlayerPopupMenu,"+nombreVict+"'>"+nombreVict+"</a>";
			if (perso.personajeAgredea.contains(tempP.getNombre()))
				perso.personajeAgredea.remove(tempP.getNombre());
			if (tempP.personajeAgredea.contains(perso.getNombre()))
				tempP.personajeAgredea.remove(perso.getNombre());
			if (tempP.getMapa().getID() != 952) {
				tempP.teleport(952, 274);
				int rand = Formulas.getRandomValor(1,3);
				if (tempP.getNivel() > perso.getNivel()) {
					switch (rand) {
					case 1:
						GestorSalida.enviar(perso, "cMK|-2|Tomás Sacre|Aquí tienes a tu objetivo, parece muy fuerte, ten mucho cuidado!!!|");
						break;
					case 2:
						GestorSalida.enviar(perso, "cMK|-2|Tomás Sacre|Aquí tienes a tu objetivo, te recomendaría que tuvieras cuidado con él...|");
						break;
					case 3:
						GestorSalida.enviar(perso, "cMK|-2|Tomás Sacre|Aquí tienes a tu objetivo, yo personalmente no me enfrentaría a él...|");
						break;
					}
				} else {
					switch (rand) {
					case 1:
						GestorSalida.enviar(perso, "cMK|-2|Tomás Sacre|Aquí tienes a tu objetivo, buena suerte!!!|");
						break;
					case 2:
						GestorSalida.enviar(perso, "cMK|-2|Tomás Sacre|Aquí tienes a tu objetivo, no creo que te suponga un grán problema|");
						break;
					case 3:
						GestorSalida.enviar(perso, "cMK|-2|Tomás Sacre|Aquí tienes a tu objetivo, trátalo bien :3|");
						break;
					}
				}
			}
			tempP.penaliza = true;
			GestorSalida.ENVIAR_cs_CHAT_MENSAJE(tempP, "<b>RECUERDA:</b> No puedes abandonar el mapa PvP hasta acabar la misión, si te desconectas o te retiras del combate, se te penalizará.", Colores.ROJO);
			GestorSalida.ENVIAR_cs_CHAT_MENSAJE_TODOS("(PVP) - El personaje <b>"+mipj+"</b> está en modo caza.\nSu objetivo es <b>"+enemigo+"</b>.\nEl <b>pvp</b> os espera", Colores.NARANJA);
			break;
		case 53:// propone intercambio desde un NPC
			try {
				String objetodar = _args.split(";")[0];
				String objetopedir = _args.split(";")[1];
				Trueque trueque = new Trueque(perso, objetopedir, objetodar);
				perso.setTrueque(trueque);
				if (objetopedir.equalsIgnoreCase("resucitar"))
					perso.revivirMascota = true;
				if (objetopedir.equalsIgnoreCase("perfecciona"))
					perso.perfecciona = true;
				if (objetopedir.equalsIgnoreCase("torrepvm"))
					perso.torrepvm = true;
				if (objetopedir.equalsIgnoreCase("elemento"))
					perso.elemento = true;
				GestorSalida.ENVIAR_ECK_PANEL_DE_INTERCAMBIOS(out, 9, "");
			} catch (Exception e) {}
			break;
		case 54:// hechar automaticamente puntos caracteristica
			try {
				if (_args.isEmpty())
					break;
				int Args = Integer.parseInt(_args);
				if (Args == 10 || Args == 11 || Args == 12 || Args == 13 || Args == 14 || Args == 15)
					perso.boostStat2(Args);
			} catch (Exception e) {}
			break;
		case 55:// pagar para ejecutar una accion
			try {
				if (_args.isEmpty())
					break;
				long precio = Integer.parseInt(_args.split(";")[0]);
				int accion = Integer.parseInt(_args.split(";")[1]);
				if (perso.getKamas() >= precio) {
					perso.setKamas(perso.getKamas() - precio);
					(new Accion(accion, "", "")).aplicar(perso, null, -1, -1);
					break;
				} else {
					GestorSalida.ENVIAR_Im_INFORMACION(perso, "182");
					break;
				}
			} catch (Exception e) {}
			break;
		case 56: // kita y agrega objeto
			try {
				String quitar = _args.split(";")[0];
				String agregar = _args.split(";")[1];
				int objModelo = Integer.parseInt(quitar.split(",")[0]);
				int cant1 = Integer.parseInt(quitar.split(",")[1]);
				int objNuevo = Integer.parseInt(agregar.split(",")[0]);
				int cantNuevo = Integer.parseInt(agregar.split(",")[1]);
				if (perso.tieneObjModeloNoEquip(objModelo, cant1)) {
					perso.removerObjetoPorModYCant(objModelo, cant1);
					Objeto nuevoObj = MundoDofus.getObjModelo(objNuevo).crearObjDesdeModelo(cantNuevo, false);
					if (!perso.addObjetoSimilar(nuevoObj, true, -1)) {
						MundoDofus.addObjeto(nuevoObj, true);
						perso.addObjetoPut(nuevoObj);
						GestorSalida.ENVIAR_OAKO_APARECER_OBJETO(out, nuevoObj);
					}
					GestorSalida.ENVIAR_Im_INFORMACION(perso, "022;" + cant1 + "~" + objModelo);
					GestorSalida.ENVIAR_Im_INFORMACION(perso, "021;" + cantNuevo + "~" + objNuevo);
				} else {
					GestorSalida.ENVIAR_Im_INFORMACION(perso, "134|43");
				}
			} catch (Exception e) {}
			break;
		case 57:// cambiar de nombre
			try {
				GestorSalida.ENVIAR_AlE_CAMBIAR_NOMBRE(out, "r");
				perso.cambiarNombre(true);
			} catch (Exception e) {}
			break;
		case 58: // agrega varios objetos, y kitar solo 1
			try {
				String quitar = _args.split(";")[0];
				String[] azar = _args.split(";")[1].split("\\|");
				int id = Integer.parseInt(quitar.split(",")[0]);
				int cant1 = Integer.parseInt(quitar.split(",")[1]);
				if (cant1 < 0) {
					perso.removerObjetoPorModYCant(id, -cant1);
					GestorSalida.ENVIAR_Im_INFORMACION(perso, "022;" + -cant1 + "~" + id);
				}
				for (String objetoazar : azar) {
					int ID = Integer.parseInt(objetoazar.split(",")[0]);
					int cantidad = Integer.parseInt(objetoazar.split(",")[1]);
					boolean enviar = true;
					if (objetoazar.split(",").length > 2)
						enviar = objetoazar.split(",")[2].equals("1");
					if (cantidad > 0) {
						ObjetoModelo OM = MundoDofus.getObjModelo(ID);
						if (OM == null)
							break;
						Objeto obj = OM.crearObjDesdeModelo(cantidad, false);
						if (!perso.addObjetoSimilar(obj, true, -1)) {
							MundoDofus.addObjeto(obj, true);
							perso.addObjetoPut(obj);
							GestorSalida.ENVIAR_OAKO_APARECER_OBJETO(out, obj);
						}
					} else {
						perso.removerObjetoPorModYCant(ID, -cantidad);
					}
					if (perso.enLinea()) {
						if (enviar) {
							if (cantidad >= 0) {
								GestorSalida.ENVIAR_Im_INFORMACION(perso, "021;" + cantidad + "~" + ID);
							} else if (cantidad < 0) {
								GestorSalida.ENVIAR_Im_INFORMACION(perso, "022;" + -cantidad + "~" + ID);
							}
						}
					}
				}
				GestorSalida.ENVIAR_Ow_PODS_DEL_PJ(perso);
			} catch (Exception e) {}
			break;
		case 100:// dar habilidad
			if (perso.getMontura() != null) {
				int habilidad = 0;
				if (_args.split(",").length == 2)
					habilidad = Formulas.getRandomValor(Integer.parseInt(_args.split(",")[0]), Integer.parseInt(_args.split(",")[1]));
				else
					habilidad = Integer.parseInt(_args);
				Dragopavo montura = perso.getMontura();
				montura.setHabilidad(habilidad + "");
				perso.setMontura(montura);
				GestorSalida.ENVIAR_Re_DETALLES_MONTURA(perso, "+", MundoDofus.getDragopavoPorID(montura.getID()));
				GestorSQL.ACTUALIZAR_MONTURA(montura, false);
			}
			break;
		case 101:// llegar a la casilla de mi esposo(pregunta del sacerdote)
			/*	if ((perso.getSexo() == 0 && perso.getCelda().getID() == 282) || (perso.getSexo() == 1 && perso.getCelda().getID() == 297)) {
				//MundoDofus.addEsposo(perso.getSexo(), perso);
			} else {
				GestorSalida.ENVIAR_Im_INFORMACION(perso, "1102");
			}*/
			break;
		case 103:// Divorciar
			if (perso.getKamas() < 50000) {
				break;
			} else {
				perso.setKamas(perso.getKamas() - 50000);
				Personaje wife = MundoDofus.getPersonaje(perso.getEsposo());
				wife.divorciar();
				perso.divorciar();
			}
			break;
		case 104:// ganar energia (caramelo)
			int energy = Integer.parseInt(_args);
			perso.agregarEnergia(energy);
			GestorSalida.ENVIAR_As_STATS_DEL_PJ(perso);
			break;
		case 206://poner objetos casa
			int idModelo = MundoDofus.getObjeto(objUsadoID).getModelo().getID();
			if (!perso.tieneObjetoID(objUsadoID))
				break;
			Mapa mapaac = perso.getMapa();
			boolean excepcion = false;
			if (perso.getCuenta().getRango() >= 5) {
				excepcion = true;
			}
			if (_args.equals(""))
				break;
			String[] stra = _args.split("-");
			String dataobj = stra[0].replace("@", "-");
			int objid = Integer.parseInt(stra[1]);
			int caminable = Integer.parseInt(stra[2]);
			int devuelve = Integer.parseInt(stra[3]);
			Casa c = MundoDofus.getCasaDentroPorMapa(mapaac.getID());
			if ((c == null || c.getDueñoID() != perso.getCuentaID()) && !excepcion) {
				GestorSalida.ENVIAR_cs_CHAT_MENSAJE(perso, "Sólo puedes usar este objeto estando en tu casa", Colores.ROJO);
				break;
			}
			if (devuelve == 0)
				idModelo = 0;
			Encriptador.replaceEnCelda(mapaac, celda, dataobj, perso, false,caminable, objid,idModelo,objUsadoID); //Hhaaeaad1y no caminable la 3a un G
			break;
		case 209://girar objetos
			Mapa macap2 = perso.getMapa();
			boolean excepcione2 = false;
			if (perso.getCuenta().getRango() >= 5) {
				excepcione2 = true;
			}
			if (!perso.tieneObjetoID(objUsadoID))
				break;
			Casa cac = MundoDofus.getCasaDentroPorMapa(macap2.getID());
			if ((cac == null || cac.getDueñoID() != perso.getCuentaID()) && !excepcione2) {
				GestorSalida.ENVIAR_cs_CHAT_MENSAJE(perso, "Sólo puedes usar este objeto estando en tu casa", Colores.ROJO);
				break;
			}
			if (!macap2._personaliza.containsKey(celda)) {
				GestorSalida.ENVIAR_cs_CHAT_MENSAJE(perso, "No hay ningún objeto para girar", Colores.ROJO);
				break;
			}
			if (macap2.getPersos(celda)) {
				GestorSalida.ENVIAR_cs_CHAT_MENSAJE(perso, "No puedes girar nada porque hay una persona.", Colores.ROJO);
				break;
			}
			Encriptador.girarObjeto(macap2, celda,perso);
			break;
		case 842://caja lootbox
			GestorSalida.enviar(perso, "#kn1");
			break;
			/*case 208://liberar casa
			Mapa macap21 = perso.getMapa();
			boolean excepcione21 = false;
			if (perso.getCuenta().getRango() >= 5) {
				excepcione21 = true;
			}
			if (!perso.tieneObjetoID(objUsadoID))
				break;
			Casa cac1 = MundoDofus.getCasaDentroPorMapa(macap21.getID());
			if ((cac1 == null || cac1.getDueñoID() != perso.getCuentaID()) && !excepcione21) {
				GestorSalida.ENVIAR_cs_CHAT_MENSAJE(perso, "Sólo puedes usar este objeto estando en tu casa", Colores.ROJO);
				break;
			}
			if (macap21._personaliza.containsKey(celda)) {
				GestorSalida.ENVIAR_cs_CHAT_MENSAJE(perso, "No puedes limpiar este espacio porque posicionaste algo que puedes quitar con el Desmontador para Casas", Colores.ROJO);
				break;
			}
			if (macap21.getCelda(celda).getPersos().size() > 0) {
				GestorSalida.ENVIAR_cs_CHAT_MENSAJE(perso, "No puedes limpiar este espacio porque hay una persona ahí.", Colores.ROJO);
				break;
			}
			Encriptador.liberaEspacio(macap21, celda,perso, _args);
			break;*/
		case 207://desmontador
			Mapa macap = perso.getMapa();
			boolean excepcione = false;
			if (perso.getCuenta().getRango() >= 5) {
				excepcione = true;
			}
			if (!perso.tieneObjetoID(objUsadoID))
				break;
			Casa ca = MundoDofus.getCasaDentroPorMapa(macap.getID());
			if ((ca == null || ca.getDueñoID() != perso.getCuentaID()) && !excepcione) {
				GestorSalida.ENVIAR_cs_CHAT_MENSAJE(perso, "Sólo puedes usar este objeto estando en tu casa", Colores.ROJO);
				break;
			}
			if (macap._personaliza.containsKey(celda)) {
				String back = macap._personaliza.get(celda).split(",")[1];
				int objdevolver = Integer.parseInt(macap._personaliza.get(celda).split(",")[2]);
				if (objdevolver != 0) {
					ObjetoModelo OM = MundoDofus.getObjModelo(objdevolver);
					if (OM != null) {
						Objeto obj = OM.crearObjDesdeModelo(1, false);
						if (!perso.addObjetoSimilar(obj, true, -1)) {
							MundoDofus.addObjeto(obj, true);
							perso.addObjetoPut(obj);
							GestorSalida.ENVIAR_OAKO_APARECER_OBJETO(out, obj);
						}
						GestorSalida.ENVIAR_Im_INFORMACION(perso, "021;" + 1 + "~" + objdevolver);
					}
				}
				Encriptador.replaceEnCelda(macap, celda, back, perso, true, 0, 0,-1,0);
			} else {
				GestorSalida.ENVIAR_cs_CHAT_MENSAJE(perso, "No hay ningún objeto para desmontar en esta posición", Colores.ROJO);
			}
			break;
		case 200:// poner un objeto en el mapa
			Mapa mapa = perso.getMapa();
			// int durabilidad = Integer.parseInt(args);
			int idModelo1 = MundoDofus.getObjeto(objUsadoID).getModelo().getID();
			if (mapa.getCercado() == null)
				break;
			Cercado cercado = mapa.getCercado();
			if (perso.getCuenta().getRango() < 4) {
				if (perso.getGremio() == null) {
					GestorSalida.ENVIAR_BN_NADA(perso);
					break;
				}
				if (!perso.getMiembroGremio().puede(8192)) {
					GestorSalida.ENVIAR_Im_INFORMACION(perso, "193");
					break;
				}
				if (cercado.getCeldasObj().size() == 0 || !cercado.getCeldasObj().contains(celda)) {
					GestorSalida.ENVIAR_BN_NADA(perso);
					break;
				}
			}
			if (cercado.getCantObjColocados() < cercado.getCantObjMax()) {
				cercado.addObjetoCria(celda, idModelo1, perso.getID());
				GestorSalida.ENVIAR_GDO_PONER_OBJETO_CRIA(mapa, celda + ";" + idModelo1 + ";1;1000;1000");
				perso.borrarObjetoEliminar(objUsadoID, 1, true);
			} else
				GestorSalida.ENVIAR_Im1223_MENSAJE_IMBORRABLE(perso, "Ya llegaste al máximo de objetos de crianza en este cercado");
			break;
		case 512:
			int mapaid = perso.getMapa().getID();
			int itemid = 0;
			int kamas = 0;
			String msg = "";
			int nextmap = 0;
			int nextcell = 0;
			boolean telep = false;
			@SuppressWarnings("unused") int valorpr = 0;
			try {
				valorpr = Integer.parseInt(_args);
			} catch (Exception e) {}
			switch (mapaid) {
			case 2084: //amuleto final jalatín,mazmo jalatós0
				/*switch (valorpr) {
				case 1:
					itemid = 15123;
					break;
				case 2:
					itemid = 15124;
					break;
				case 3:
					itemid = 15125;
					break;
				}
				break;
			case 9785: //elixir ilimitado de vida, mazmo escarahojas0
				switch (valorpr) {
				case 1:
					itemid = 14805;
					break;
				case 2:
					itemid = 12893;
					break;
				case 3:
					itemid = 16016;
					break;
				}
				break;
			case 10165: //escudo lasponja, mazmo enarenada0
				switch (valorpr) {
				case 1:
					itemid = 16017;
					break;
				case 2:
					itemid = 16033;
					break;
				case 3:
					itemid = 17109;
					break;
				}
				break;
			case 10364: //sombero especial deincarnam, mazmo incarnam0
				switch (valorpr) {
				case 1:
					itemid = 17110;
					break;
				case 2:
					itemid = 18528;
					break;
				case 3:
					itemid = 18638;
					break;
				}
				break;
			case 9579: //escudo mistico de los crujidore mazmo crujidores
				switch (valorpr) {
				case 1:
					itemid = 30003;
					break;
				case 2:
					itemid = 40000;
					break;
				case 3:
					itemid = 40001;
					break;
				}
				break;
			case 9786: //mazmorra de los campos, ardila de los campos
				switch (valorpr) {
				case 1:
					itemid = 40002;
					break;
				case 2:
					itemid = 40003;
					break;
				case 3:
					itemid = 40004;
					break;
				}
				break;
			case 9522: //Sombero definitivo del tofu, mazmorra tofus
				switch (valorpr) {
				case 1:
					itemid = 40007;
					break;
				case 2:
					itemid = 40053;
					break;
				case 3:
					itemid = 40054;
					break;
				}
				break;
			case 11891: //anillo elemental mazmo blop
				switch (valorpr) {
				case 1:
					itemid = 40057;
					break;
				case 2:
					itemid = 40058;
					break;
				case 3:
					itemid = 40063;
					break;
				}
				break;
			case 11940://anillo magico perdido mazmo fongos 3
				itemid = 40014;
				break;
			case 7518://anillo bworker final mazmo bworker 3
				itemid = 40176;
				break;
			case 8497://botas de movilidad extrema mazmo pandala 1
				switch (valorpr) {
				case 1:
					itemid = 14623;
					break;
				case 2:
					itemid = 14804;
					break;
				case 3:
					itemid = 16015;
					break;
				}
				break;
			case 8351://cueva de las bulbas, dofus oscuro
				switch (valorpr) {
				case 1:
					itemid = 40064;
					break;
				case 2:
					itemid = 50050;
					break;
				case 3:
					itemid = 50053;
					break;
				}
				break;
			case 9989://escudo final del rey dragocerdo mazmo dragocerdo 1
				switch (valorpr) {
				case 1:
					itemid = 17501;
					break;
				case 2:
					itemid = 30006;
					break;
				case 3:
					itemid = 40006;
					break;
				}
				break;
			case 9126://anillo abraknido legendario mazmo abraknidos 1
				switch (valorpr) {
				case 1:
					itemid = 40017;
					break;
				case 2:
					itemid = 40018;
					break;
				case 3:
					itemid = 40020;
					break;
				}
				break;
			case 9717://sombero de relax mazmo trankitronco 1
				switch (valorpr) {
				case 1:
					itemid = 40047;
					break;
				case 2:
					itemid = 40050;
					break;
				case 3:
					itemid = 40052;
					break;
				}
				break;
			case 8978: //Hacha de guerra mazmo skonk 2
				switch (valorpr) {
				case 1:
					itemid = 15122;
					break;
				case 2:
					itemid = 30011;
					break;
				}
				break;
			case 9716://capa oscura santuario mascotas
				switch (valorpr) {
				case 1:
					itemid = 50058;
					break;
				case 2:
					itemid = 50061;
					break;
				case 3:
					itemid = 50062;
					break;
				}
				break;
			case 9649://domador de bestias  mazmo canidos 2
				switch (valorpr) {
				case 1:
					itemid = 30012;
					break;
				case 2:
					itemid = 40008;
					break;
				}
				break;
			case 9767: //amuleto rey bwork mazmo bworker
				switch (valorpr) {
				case 1:
					itemid = 50060;
					break;
				case 2:
					itemid = 50081;
					break;
				case 3:
					itemid = 50084;
					break;
				}
				break;
			case 10110://casco dragohuevo dorado mazmo dragohuevo 2
				switch (valorpr) {
				case 1:
					itemid = 40009;
					break;
				case 2:
					itemid = 40010;
					break;
				}
				break;
			case 10150: //daga legendaria de fuego ,ratas amakna 2
				switch (valorpr) {
				case 1:
					itemid = 40015;
					break;
				case 2:
					itemid = 40011;
					break;
				}
				break;
			case 10199://espada legendaria de hielo, rata brakmar 2 
				switch (valorpr) {
				case 1:
					itemid = 40092;
					break;
				case 2:
					itemid = 40205;
					break;
				}
				break;
			case 10213://ratas bonta pala legendaria de vitalidad 2
				switch (valorpr) {
				case 1:
					itemid = 40213;
					break;
				case 2:
					itemid = 50024;
					break;
				}
				break;
			case 9604: //capa del maestro de los cuervos maestro cuerbook biblioteca 2
				switch (valorpr) {
				case 1:
					itemid = 50026;
					break;
				case 2:
					itemid = 50027;
					break;
				}
				break;
				/*case 11101://amuleto del pirata jack otomai 
				itemid = 70025;
				break;
			case 10806://amuleto del pirata ahogado otomai
				itemid = 70026;
				break;
			case 10813: //casco del cientifico loco  tynril 3
				itemid = 50037;
				break;
			case 11235: //Escudo del Barril de Cerveza del Capitán
				itemid = 70028;
				break;
			case 11234: //Botas bañadas en mugre
				itemid = 70029;
				break;
			case 11518: //anillo multielemental
				itemid = 70030;
				break;
			case 11517://anillo rasgalcance
				itemid = 70031;
				break;
			case 11075://anillo licor de planta
				itemid = 70032;
				break;
			case 2119: //Cinturón Alma de Esqueleto
				switch (valorpr) {
				case 1:
					itemid = 50085;
					break;
				case 2:
					itemid = 50063;
					break;
				case 3:
					itemid = 50064;
					break;
				}
				break;
			case 1842://taparrabos de moon r3
				itemid = 50031;
				break;
				 */
			case 10438: //mapa kamas 1
				//kamas = 10000;
				telep = false;
				msg = "Has ganado x3 <b>Llave Maestra R0</b>.";
				itemid = 50100;
				nextmap = 25046;
				nextcell = 154;
				break;
			case 10439: //mapa kamas 1
				//kamas = 10000;
				telep = false;
				msg = "Has ganado x3 <b>Llaves Maestra R1</b>.";
				itemid = 50101;
				nextmap = 25046;
				nextcell = 154;
				break;
			case 10440: //mapa kamas 1
				//kamas = 10000;
				telep = false;
				msg = "Has ganado x3 <b>Llaves Maestra R2</b>.";
				itemid = 50102;
				nextmap = 25046;
				nextcell = 154;
				break;
			case 10441: //mapa kamas 1
				//kamas = 10000;
				telep = false;
				msg = "Has ganado x3 <b>Llaves Maestra R3</b>.";
				itemid = 50103;
				nextmap = 25046;
				nextcell = 154;
				break;
			}
			perso.updateObjetivoRecolecta(mapaid,1,"mazmorra", false);
			if (kamas > 0) {
				long cant1 = kamas;
				long tempKamas = perso.getKamas();
				long nuevasKamas = tempKamas + cant1;
				if (nuevasKamas < 0)
					nuevasKamas = 0;
				perso.setKamas(nuevasKamas);
				if (perso.enLinea())
					GestorSalida.ENVIAR_As_STATS_DEL_PJ(perso);
				if (msg != "") {
					GestorSalida.ENVIAR_Im1223_MENSAJE_IMBORRABLE(perso, msg);
				}
			}
			if (mapaid >= 10438 && mapaid <= 10441) {
				if (itemid != 0) {
					perso.crearItem(itemid, 3);
				}
			}
			if (nextmap != 0 && nextcell != 0) {
				perso.teleport((short) nextmap, nextcell);
			}
			if (telep) {
				perso.teleport((short) 7411, 450);
			}
			break;
		case 551://pocimas
			int pocimalvl = 0;
			try {
				pocimalvl = Integer.parseInt(_args);
			} catch (Exception e) {}
			switch (pocimalvl) {
			case 1:
				perso.crearItem(50280, 1);
				break;
			case 2:
				perso.crearItem(50281, 1);
				break;
			case 3:
				perso.crearItem(50282, 1);
				break;
			}
			perso.teleport((short) 7411, 450);
			break;
		case 552: //subir nivel
			int subenivel = 0;
			try {
				subenivel = Integer.parseInt(_args);
			} catch (Exception e) {}

			if (subenivel <= 0)
				break;
			int lvl = (perso.getNivel()+subenivel);
			while (perso.getNivel() < lvl) {
				if (perso.getNivel() >= Emu.MAX_NIVEL)
					break;
				perso.subirNivel(true, false);
			}
			GestorSalida.ENVIAR_ASK_PERSONAJE_SELECCIONADO(out, perso);
			GestorSalida.ENVIAR_SL_LISTA_HECHIZOS(perso);
			GestorSalida.ENVIAR_As_STATS_DEL_PJ(perso);
			break;
		case 201:// colocar un primsa
			try {
				int celdapj = perso.getCelda().getID();
				Mapa tMapa = perso.getMapa();
				SubArea subarea = tMapa.getSubArea();
				Area area = subarea.getArea();
				int alineacion = perso.getAlineacion();
				if (celdapj <= 0) {
					break;
				}
				if (perso.getNivel() < 250) {
					GestorSalida.ENVIAR_cs_CHAT_MENSAJE(perso, "Necesitas tener un nivel superior a 250 para poner un prisma", Colores.ROJO);
					break;
				}
				if (alineacion == 0 || alineacion == 3) {
					GestorSalida.ENVIAR_Im_INFORMACION(perso, "134|43");
					break;
				}
				if (!perso.mostrarAlas()) {
					GestorSalida.ENVIAR_Im_INFORMACION(perso, "1148");
					break;
				}//TODO:Mirar db es taller
				if (tMapa.esArena() || tMapa.esCasa() || tMapa.esTaller() || tMapa.getID() > 13000) {
					GestorSalida.ENVIAR_Im_INFORMACION(perso, "1146");
					break;
				}
				if (MundoDofus.mapasBoost.contains(tMapa.getID())) {
					GestorSalida.ENVIAR_cs_CHAT_MENSAJE(perso, "No puedes poner prismas en este mapa", Colores.ROJO);
					return;
				}
				if (tMapa.getAncho() < 15) {
					GestorSalida.ENVIAR_cs_CHAT_MENSAJE(perso, "No puedes poner prismas en este mapa", Colores.ROJO);
					return;
				}
				if (subarea.getAlineacion() != 0 || !subarea.getConquistable() || tMapa.getSubArea().getPrismaID() != 0) {
					GestorSalida.ENVIAR_Im_INFORMACION(perso, "1149");
					break;
				}
				if (!perso.tieneObjModeloNoEquip(8990, 1))
					return;
				perso.removerObjetoPorModYCant(8990, 1);
				Prisma prisma = new Prisma(MundoDofus.getSigIDPrisma(), alineacion, 1, tMapa.getID(), celdapj, 0, -1);
				subarea.setAlineacion(alineacion);
				subarea.setPrismaID(prisma.getID());
				for (Personaje z : MundoDofus.getPJsEnLinea()) {
					if (z.getAlineacion() == 0) {
						GestorSalida.ENVIAR_am_MENSAJE_ALINEACION_SUBAREA(z, subarea.getID() + "|" + alineacion + "|1");
						if (area.getAlineacion() == 0)
							GestorSalida.ENVIAR_aM_MENSAJE_ALINEACION_AREA(z, area.getID() + "|" + alineacion);
						continue;
					}
					GestorSalida.ENVIAR_am_MENSAJE_ALINEACION_SUBAREA(z, subarea.getID() + "|" + alineacion + "|0");
					if (area.getAlineacion() == 0)
						GestorSalida.ENVIAR_aM_MENSAJE_ALINEACION_AREA(z, area.getID() + "|" + alineacion);
				}
				if (area.getAlineacion() == 0) {
					area.setPrismaID(prisma.getID());
					area.setAlineacion(alineacion);
					prisma.setAreaConquistada(area.getID());
				}
				MundoDofus.addPrisma(prisma);
				GestorSQL.AGREGAR_PRISMA(prisma);
				GestorSalida.ENVIAR_GM_PRISMA_A_MAPA(tMapa, prisma);
			} catch (Exception e) {}
			break;
		case 350:
			int item1 = perso.regaloRandom();
			int item2 = perso.regaloRandom();
			int item3 = perso.regaloRandom();
			int item4 = perso.regaloRandom();
			int itemfinal = 0;
			StringBuilder finalobj = new StringBuilder("");
			for (int i = 0; i < 4; ++i) {
				switch (i) {
				case 0:
					itemfinal = item1;
					break;
				case 1:
					itemfinal = item2;
					break;
				case 2:
					itemfinal = item3;
					break;
				case 3:
					itemfinal = item4;
					break;
				}
				if (!Emu.regaloMis.contains(itemfinal))
					break;
				ObjetoModelo OM = MundoDofus.getObjModelo(itemfinal);
				Objeto obj = OM.crearObjDesdeModelo(1, false);
				if (!perso.addObjetoSimilar(obj, true, -1)) {
					MundoDofus.addObjeto(obj, true);
					perso.addObjetoPut(obj);
					finalobj.append("OAKO"+obj.stringObjetoConGuiño()).append((char) 0x00);
				}
				try {
					Thread.sleep(100);
				} catch (InterruptedException e) {}
			}
			GestorSalida.enviar(perso, finalobj.toString());
			GestorSalida.ENVIAR_Ow_PODS_DEL_PJ(perso);
			break;
		case 228:// Realizar animacion de juegos artificiales
			int animacionID = Integer.parseInt(_args);
			Animacion animacion = MundoDofus.getAnimacion(animacionID);
			if (perso.getPelea() != null)
				return;
			perso.cambiarOrientacion(1);
			GestorSalida.ENVIAR_GA_ACCION_JUEGO_AL_MAPA(perso, perso.getMapa(), "0", 228, perso.getID() + ";" + celda + "," + Animacion.preparaAGameAccion(animacion), "");
			break;
		case 1000: // Dar mision
			int misionID = Integer.parseInt(_args);
			Misiones.addListaMisiones(misionID, perso, true);
			break;
		case 1001: // Comprobar mision
			Misiones.checkMision(perso, 0);
			break;
		case 223:
			if (perso.getKamas()< 200000) {
				GestorSalida.ENVIAR_cs_CHAT_MENSAJE(perso, "No tienes suficientes Kamas para el viaje.", Colores.ROJO); 
				return;
			}
			perso.setKamas(perso.getKamas()-200000);
			perso.teleport((short) 10427, 369);
			break;
		case 1005:
			if ((System.currentTimeMillis() - perso.get_tiempoUltSalvada()) < 360000 || perso.getPelea() != null) {
				GestorSalida.ENVIAR_BN_NADA(out);
				return;
			}
			perso.set_tiempoUltSalvada(System.currentTimeMillis());
			GestorSQL.SALVAR_PERSONAJE(perso, true);
			break;
		case 1006:
			StringBuilder strc = new StringBuilder();
			boolean prim = false;
			String msgc = "";
			for (Entry<String, String> coms : MundoDofus.comandosEmu.entrySet()) {
				if (coms.getKey().equalsIgnoreCase("comandos")) {
					msgc = "\n"+coms.getValue().split("º")[4]+"\n\n";
					continue;
				}
				if (!prim)
					strc.append("."+coms.getKey()+" = "+coms.getValue().split("º")[3]);
				else
					strc.append("\n."+coms.getKey()+" = "+coms.getValue().split("º")[3]);
				prim = true;
			}
			GestorSalida.ENVIAR_cs_CHAT_MENSAJE(perso, msgc+strc.toString(), Emu.COLOR_MENSAJE);
			break;
		case 277:
			int darogr = Integer.parseInt(_args);
			GestorSQL.setPuntoCuenta(GestorSQL.getPuntosCuenta(perso.getCuentaID()) + darogr, perso.getCuentaID());
			GestorSalida.ENVIAR_cs_CHAT_MENSAJE(perso, "Has ganado "+darogr+" puntos vip", Colores.VERDE); 
			break;
		case 1007:
			int mispuntos = GestorSQL.getPuntosCuenta(perso.getCuentaID());
			if (mispuntos < 0)
				mispuntos = 0;
			GestorSalida.ENVIAR_cs_CHAT_MENSAJE(perso, "Tienes un total de "+mispuntos+" puntos vip", Emu.COLOR_MENSAJE);
			break;
		case 931://add titulos
			int idtit = Integer.parseInt(_args);
			perso.addTitulos(idtit);
			break;
		case 944://impuesto casa
			Casa cas = Casa.getCasaDePj(perso);
			if (cas != null)
				cas.pagar(perso);
			else {
				GestorSalida.ENVIAR_cs_CHAT_MENSAJE(perso, "No tienes ninguna casa para pagar el impuesto", Colores.ROJO); 
			}
			break;
		case 995://cultivar
			if (perso.pagadoImpuesto) {
				GestorSalida.ENVIAR_cs_CHAT_MENSAJE(perso, "Ya tienes un permiso, eres libre de coger lo que quieras!!!", Colores.ROJO); 
				return;
			}
			int mispuntos1 = GestorSQL.getPuntosCuenta(perso.getCuentaID());
			if (mispuntos1 < 40) {
				GestorSalida.ENVIAR_cs_CHAT_MENSAJE(perso, "Necesitas <b>40 Puntos VIP</b> para obtener el permiso", Colores.ROJO); 
				return;
			}
			perso.pagadoImpuesto = true;
			GestorSalida.ENVIAR_cs_CHAT_MENSAJE(perso, "Permiso concedido!!!", Colores.VERDE); 
			break;
		case 5124:
			MundoDofus.ReclamaGema(perso);
			break;
		case 5151://entrar reto sacerdote
			int requis = Integer.parseInt(_args);
			if (requis == 1) {
				if (perso._resets < 1) {
					GestorSalida.ENVIAR_cs_CHAT_MENSAJE(perso, "Necesitas ser R1 para entrar a esta mazmorra", Colores.ROJO); 
					break;
				} else
					perso.teleport(25100, 280);
			} else if (requis == 2) {
				if (perso._resets < 2) {
					GestorSalida.ENVIAR_cs_CHAT_MENSAJE(perso, "Necesitas ser R2 para entrar a esta mazmorra", Colores.ROJO); 
					break;
				} else
					perso.teleport(25101, 280);
			} else if (requis == 3) {
				if (perso._resets < 3) {
					GestorSalida.ENVIAR_cs_CHAT_MENSAJE(perso, "Necesitas ser R3 para entrar a esta mazmorra", Colores.ROJO); 
					break;
				} else
					perso.teleport(25102, 280);
			} else if (requis == 4) {
				if (!perso.accionesPJ.contains(18)) {
					GestorSalida.ENVIAR_cs_CHAT_MENSAJE(perso, "Necesitas el título de Campeón para entrar a esta mazmorra", Colores.ROJO); 
					break;
				} else
					perso.teleport(25115, 280);
			}
			break;
		case 5252://entrar dioses
			if (!perso._titulos.contains(129)) {
				GestorSalida.ENVIAR_cs_CHAT_MENSAJE(perso, "Necesitas el título de Infernal para entrar a esta mazmorra", Colores.ROJO); 
				break;
			} else
				perso.teleport(27124, 741);
			break;
		case 5253://salir dioses
			int rndd = Formulas.getRandomValor(1,7);
			int elidd = 0;
			switch (rndd) {
			case 1:
				elidd = 50017;
				break;
			case 2:
				elidd = 50016;
				break;
			case 3:
				elidd = 10190;
				break;
			case 4:
				elidd = 30014;
				break;
			case 5:
				elidd = 30015;
				break;
			case 6:
				elidd = 50080;
				break;
			case 7:
				elidd = 30016;
				break;
			}
			if (elidd != 0)
				perso.crearItem(elidd, 1);
			perso.addTitulos(130);
			perso.teleport(7411, 280);
			break;
		case 5150://recompensa reto sacerdote
			int eltipo = Integer.parseInt(_args);
			int randomitem = Formulas.getRandomValor(1,7);
			int iditem = 0;
			if (eltipo == 1) {
				switch (randomitem) {
				case 1:
					iditem = 50216;
					break;
				case 2:
					iditem = 50051;
					break;
				case 3:
					iditem = 50070;
					break;
				case 4:
					iditem = 40017;
					break;
				case 5:
					iditem = 50020;
					break;
				case 6:
					iditem = 14623;
					break;
				case 7:
					iditem = 40020;
					break;
				default:
					iditem = 50216;
					break;
				}
				perso.addTitulos(125);
				perso.crearItem(iditem, 1);
				if (!perso.accionesPJ.contains(16))
					perso.accionesPJ.add(16);
			} else if (eltipo == 2) {
				switch (randomitem) {
				case 1:
					iditem = 50222;
					break;
				case 2:
					iditem = 50056;
					break;
				case 3:
					iditem = 50075;
					break;
				case 4:
					iditem = 985501;
					break;
				case 5:
					iditem = 50025;
					break;
				case 6:
					iditem = 40047;
					break;
				case 7:
					iditem = 40074;
					break;
				default:
					iditem = 40074;
					break;
				}
				perso.addTitulos(126);
				perso.crearItem(iditem, 1);
				if (!perso.accionesPJ.contains(17))
					perso.accionesPJ.add(17);
			} else if (eltipo == 3) {
				switch (randomitem) {
				case 1:
					iditem = 50274;
					break;
				case 2:
					iditem = 50058;
					break;
				case 3:
					iditem = 50081;
					break;
				case 4:
					iditem = 40013;
					break;
				case 5:
					iditem = 50028;
					break;
				case 6:
					iditem = 50031;
					break;
				case 7:
					iditem = 50252;
					break;
				default:
					iditem = 50252;
					break;
				}
				perso.addTitulos(127);
				perso.crearItem(iditem, 1);
				if (!perso.accionesPJ.contains(18))
					perso.accionesPJ.add(18);
			} else if (eltipo == 4) {//sala infernal
				perso.addTitulos(129);
				perso.crearItem(985505, 1);
			}
			if (perso.accionesPJ.contains(16) && perso.accionesPJ.contains(17) && perso.accionesPJ.contains(18)) {//dar titulo
				perso.addTitulos(128);
			}
			perso.teleport(7411, 280);
			break;
		case 5281://evento
			if (MundoDofus.mapaPortal == null)
				break;
			for (Personaje perso1 : MundoDofus.getPJsEnLinea()) {
				if (perso1 == null)
					continue;
				String packet = "cs<font color='#" + Colores.NARANJA + "'>"+perso.getNombre()+Idiomas.getTexto(perso1.getCuenta().idioma, 186) + "</font>";
				GestorSalida.enviar(perso1, packet);
			}
			perso.teleport(27105,301);
			break;
		case 5161://recompensa evento
			int randomrec = Formulas.getRandomValor(1,2);
			if (randomrec == 1)
				perso.crearItem(985506, 1);
			else
				perso.crearItem(40016, 1);
			perso.teleport(7411, 280);
			break;
		case 1201://entra castillo
			if (perso.tieneMisione(12130)) {
				perso.teleport(10358,338);
			} else {
				GestorSalida.ENVIAR_cs_CHAT_MENSAJE(perso, "No puedes entrar a esta torre sin haber aceptado la misión", Colores.ROJO); 
			}
			break;
		case 1202://entra castillo
			if (!perso.accionesPJ.contains(26)) {
				perso.teleport(10357,323);
			} else {
				GestorSalida.ENVIAR_cs_CHAT_MENSAJE(perso, "Las princesas no te dejan subir a la parte alta del castillo", Colores.ROJO); 
			}
			break;
		case 1203://arañas
			if (!perso.accionesPJ.contains(27)) {
				perso.teleport(10356,196);
			} else {
				GestorSalida.ENVIAR_cs_CHAT_MENSAJE(perso, "El sótano está cerrado!!!", Colores.ROJO); 
			}
			break;
		case 1500://recompensa taberna
			perso.addTitulos(131);
			if (!perso.accionesPJ.contains(24))
				perso.accionesPJ.add(24);
			perso.teleport(10302,341);
			break;
		case 1501://recompensa princesas
			perso.addTitulos(132);
			if (!perso.accionesPJ.contains(26))
				perso.accionesPJ.add(26);
			perso.teleport(10307,325);
			break;
		case 1502://recompensa princesas
			if (!perso.accionesPJ.contains(27))
				perso.accionesPJ.add(27);
			perso.teleport(10354,123);
			break;
		case 1503://toros
			perso.crearItem(281, 100);
			if (!perso.accionesPJ.contains(29))
				perso.accionesPJ.add(29);
			perso.teleport(10340,221);
			break;
		case 1504://harina
			if (!perso.accionesPJ.contains(30)) {
				perso.crearItem(71500, 15);
				perso.accionesPJ.add(30);
			} else {
				GestorSalida.ENVIAR_cs_CHAT_MENSAJE(perso, "Sólo te puedes servir 1 vez de este ingrediente tan especial", Colores.ROJO); 
			}
			break;
		case 1505://sal
			if (!perso.accionesPJ.contains(31)) {
				perso.crearItem(71501, 15);
				perso.accionesPJ.add(31);
			} else {
				GestorSalida.ENVIAR_cs_CHAT_MENSAJE(perso, "Sólo te puedes servir 1 vez de este ingrediente tan especial", Colores.ROJO); 
			}
			break;
		case 1506://conversion vip
			perso.getCuenta()._vip = 1;
			GestorSQL.ACTUALIZAR_VIP(perso.getCuenta());
			GestorSalida.ENVIAR_As_STATS_DEL_PJ(perso);
			GestorSalida.ENVIAR_GM_REFRESCAR_PJ_EN_MAPA(perso.getMapa(), perso);
			GestorSalida.ENVIAR_cs_CHAT_MENSAJE(perso, "Felicidades, acabas de convertirte en un miembro VIP!!!", Colores.VERDE); 
			break;
		case 1510://
			if (!MundoDofus.eventoLarvas)
				return;
			if (MundoDofus.empezocarrera)
				return;
			int larva = Integer.parseInt(_args);
			if (larva < 0 && larva > 4)
				break;
			int puntoslarva = GestorSQL.getPuntosCuenta(perso.getCuentaID());
			if (puntoslarva < 50) {
				GestorSalida.ENVIAR_cs_CHAT_MENSAJE(perso, "Necesitas <b>50 Puntos VIP</b> para participar en este evento", Colores.ROJO); 
				break;
			}
			boolean multi = false;
			for (Personaje pjs : MundoDofus.ipsLarvas) {
				if (pjs == perso)
					continue;
				if (pjs.getCuenta().getActualIP().compareTo(perso.getCuenta().getActualIP()) == 0) {
					multi = true;
					break;
				}
			}
			if (multi) {
				GestorSalida.ENVIAR_cs_CHAT_MENSAJE(perso, "No se admiten multicuentas en este evento", Colores.ROJO); 
				break;
			}
			if (MundoDofus.larva1.contains(perso) || MundoDofus.larva2.contains(perso) || MundoDofus.larva3.contains(perso) || MundoDofus.larva4.contains(perso)) {
				GestorSalida.ENVIAR_cs_CHAT_MENSAJE(perso, "Has abandonado tu apuesta por la <b>"+perso.larva+"</b>", Colores.ROJO);
				if (MundoDofus.larva1.contains(perso))
					MundoDofus.larva1.remove(perso);
				if (MundoDofus.larva2.contains(perso))
					MundoDofus.larva2.remove(perso);
				if (MundoDofus.larva3.contains(perso))
					MundoDofus.larva3.remove(perso);
				if (MundoDofus.larva4.contains(perso))
					MundoDofus.larva4.remove(perso);
			}
			String nombre = "";
			switch (larva) {
				case 1:
					MundoDofus.larva1.add(perso);
					nombre = "Larva Zafiro";
					break;
				case 2:
					MundoDofus.larva2.add(perso);
					nombre = "Larva Ex-Campeona";
					break;
				case 3:
					MundoDofus.larva3.add(perso);
					nombre = "Larva Esmeralda";
					break;
				case 4:
					MundoDofus.larva4.add(perso);
					nombre = "Larva Rubí";
					break;
				default:
					return;
			}
			if (MundoDofus.ipsLarvas.contains(perso))
				MundoDofus.ipsLarvas.remove(perso);
			MundoDofus.boteLarva += 50;
			perso.larva = nombre;
			MundoDofus.ipsLarvas.add(perso);
			GestorSQL.setPuntoCuenta(GestorSQL.getPuntosCuenta(perso.getCuentaID()) - 50, perso.getCuentaID());
			GestorSalida.ENVIAR_cs_CHAT_MENSAJE(perso, "Has apostado por <b>"+nombre+"</b> buena suerte!!!", Colores.ROJO); 
			break;
		case 912:
			if (!perso.tieneObjModeloNoEquip(985545, 1))
				return;
			perso.removerObjetoPorModYCant(985545, 1);
			perso._lugaresHechizos.clear();
			perso._hechizos.clear();
			perso.etapa = 1;
			perso.buffClase = -1;
			perso.actualHechizos = MundoDofus.getHechizoAprender(perso.etapa, perso);
			GestorSalida.enviar(perso, "#kd"+perso.actualHechizos+","+perso.etapa+";"+perso.yaactualizo);
			break;
		default:
			System.out.println("Accion ID = " + _ID + " no implantado");
			break;
		}
	}

	public int getID () {
		return _ID;
	}
}