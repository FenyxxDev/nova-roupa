import { TipoTecido } from './tipo-tecido.model';
import { StatusLote } from './status-lote.model';

export interface LoteConsulta {
  id: number;
  tipoTecido: TipoTecido;
  pesoKg: number;
  /** Preço de referência em reais por quilo; null/ausente quando não informado. */
  precoBaseKg?: number | null;
  metragemAproximada: number | null;
  corPredominante: string;
  descricao: string | null;
  fotosUrls: string | null;
  localizacao: string;
  status: StatusLote;
  dataPublicacao: string;
}