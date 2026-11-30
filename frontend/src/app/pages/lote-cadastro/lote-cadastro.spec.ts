import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { Router, provideRouter } from '@angular/router';
import { vi } from 'vitest';
import { environment } from '../../../environments/environment';
import { LoteResponse } from '../../models/lote-response.model';
import { StatusLote } from '../../models/status-lote.model';
import { TipoTecido } from '../../models/tipo-tecido.model';
import { LoteCadastro } from './lote-cadastro';

const URL_LOTES = `${environment.apiUrl}/lotes`;

function resposta(id = 7): LoteResponse {
  return {
    id,
    vendedor: 'vendedor',
    tipoTecido: TipoTecido.JEANS,
    pesoKg: 12,
    metragemAproximada: 8,
    corPredominante: 'azul índigo',
    descricao: null,
    fotosUrls: null,
    localizacao: 'São Paulo',
    status: StatusLote.DISPONIVEL,
    dataPublicacao: '2026-11-18T10:00:00',
  };
}

describe('LoteCadastro', () => {
  let httpMock: HttpTestingController;

  beforeEach(async () => {
    sessionStorage.clear();
    await TestBed.configureTestingModule({
      imports: [LoteCadastro],
      providers: [
        provideRouter([
          { path: 'catalogo', children: [] },
          { path: 'lotes/novo', children: [] },
        ]),
        provideHttpClient(),
        provideHttpClientTesting(),
      ],
    }).compileComponents();
    httpMock = TestBed.inject(HttpTestingController);
  });

  afterEach(() => {
    httpMock.verify();
    sessionStorage.clear();
  });

  /** Preenche os campos obrigatórios com valores válidos. */
  function preencherValido(componente: LoteCadastro): void {
    componente.formulario.setValue({
      tipoTecido: TipoTecido.JEANS,
      pesoKg: 12,
      metragemAproximada: 8,
      precoBaseKg: 9.5,
      corPredominante: 'azul índigo',
      descricao: 'Retalhos com pequenas manchas.',
      localizacao: 'São Paulo',
    });
  }

  it('não envia um formulário vazio e mostra as mensagens de validação', () => {
    const fixture = TestBed.createComponent(LoteCadastro);
    const componente = fixture.componentInstance;

    componente.enviar();
    fixture.detectChanges();

    httpMock.expectNone(URL_LOTES);
    expect(componente.formulario.invalid).toBe(true);
    expect(componente.campoInvalido('tipoTecido')).toBe(true);
    expect(componente.campoInvalido('pesoKg')).toBe(true);
    expect(componente.campoInvalido('corPredominante')).toBe(true);
    expect(componente.campoInvalido('localizacao')).toBe(true);
  });

  it('recusa peso abaixo de 1 kg', () => {
    const fixture = TestBed.createComponent(LoteCadastro);
    const componente = fixture.componentInstance;

    preencherValido(componente);
    componente.formulario.controls.pesoKg.setValue(0.5);
    componente.enviar();

    httpMock.expectNone(URL_LOTES);
    expect(componente.formulario.controls.pesoKg.hasError('min')).toBe(true);
  });

  it('publica o lote e redireciona para a vitrine', () => {
    const fixture = TestBed.createComponent(LoteCadastro);
    const componente = fixture.componentInstance;
    const router = TestBed.inject(Router);
    const navegar = vi.spyOn(router, 'navigate').mockResolvedValue(true);

    preencherValido(componente);
    componente.enviar();

    const pedido = httpMock.expectOne(URL_LOTES);
    expect(pedido.request.method).toBe('POST');
    expect(pedido.request.body).toEqual({
      tipoTecido: TipoTecido.JEANS,
      pesoKg: 12,
      metragemAproximada: 8,
      precoBaseKg: 9.5,
      corPredominante: 'azul índigo',
      descricao: 'Retalhos com pequenas manchas.',
      localizacao: 'São Paulo',
    });
    pedido.flush(resposta());

    expect(componente.enviando()).toBe(false);
    expect(navegar).toHaveBeenCalledWith(['/catalogo']);
  });

  it('envia fotos depois de criar o lote e receber seu ID', () => {
    const fixture = TestBed.createComponent(LoteCadastro);
    const componente = fixture.componentInstance;
    const router = TestBed.inject(Router);
    const navegar = vi.spyOn(router, 'navigate').mockResolvedValue(true);
    const foto = new File([new Uint8Array([0x89, 0x50, 0x4e, 0x47])], 'amostra.png', {
      type: 'image/png',
    });

    preencherValido(componente);
    componente.fotosAlteradas([{
      id: 1,
      nome: foto.name,
      tamanho: foto.size,
      tipo: foto.type,
      url: 'blob:preview',
      ficheiro: foto,
    }]);
    componente.enviar();

    httpMock.expectOne(URL_LOTES).flush(resposta(42));
    httpMock.expectOne(`${URL_LOTES}/42`).flush(resposta(42));
    const upload = httpMock.expectOne(`${URL_LOTES}/42/fotos`);
    expect(upload.request.method).toBe('POST');
    expect(upload.request.body).toBeInstanceOf(FormData);
    expect((upload.request.body as FormData).getAll('fotos')).toHaveLength(1);
    upload.flush({ urls: ['/api/uploads/00000000-0000-0000-0000-000000000001.png'] });

    expect(componente.enviando()).toBe(false);
    expect(navegar).toHaveBeenCalledWith(['/catalogo']);
  });

  it('permite repetir upload com falha sem criar um segundo lote', () => {
    const fixture = TestBed.createComponent(LoteCadastro);
    const componente = fixture.componentInstance;
    const router = TestBed.inject(Router);
    const navegar = vi.spyOn(router, 'navigate').mockResolvedValue(true);
    const foto = new File([new Uint8Array([0x89, 0x50, 0x4e, 0x47])], 'amostra.png', {
      type: 'image/png',
    });

    preencherValido(componente);
    componente.fotosAlteradas([{
      id: 1,
      nome: foto.name,
      tamanho: foto.size,
      tipo: foto.type,
      url: 'blob:preview',
      ficheiro: foto,
    }]);
    componente.enviar();

    httpMock.expectOne(URL_LOTES).flush(resposta(43));
    httpMock.expectOne(`${URL_LOTES}/43`).flush(resposta(43));
    httpMock.expectOne(`${URL_LOTES}/43/fotos`)
      .flush({ message: 'temporário' }, { status: 503, statusText: 'Service Unavailable' });

    expect(componente.loteCriadoId()).toBe(43);
    expect(navegar).not.toHaveBeenCalled();
    componente.enviar();
    httpMock.expectNone(URL_LOTES);
    httpMock.expectOne(`${URL_LOTES}/43`).flush(resposta(43));
    const retry = httpMock.expectOne(`${URL_LOTES}/43/fotos`);
    retry.flush({ urls: ['/api/uploads/00000000-0000-4000-8000-000000000043.png'] });

    expect(componente.loteCriadoId()).toBeNull();
    expect(navegar).toHaveBeenCalledWith(['/catalogo']);
  });

  it('mostra mensagem de erro quando o backend recusa os dados', () => {
    const fixture = TestBed.createComponent(LoteCadastro);
    const componente = fixture.componentInstance;

    preencherValido(componente);
    componente.enviar();
    httpMock
      .expectOne(URL_LOTES)
      .flush({ message: 'inválido' }, { status: 400, statusText: 'Bad Request' });

    expect(componente.enviando()).toBe(false);
    expect(componente.erroEnvio()).toContain('recusou os dados');
  });

  it('omite campos opcionais vazios do payload', () => {
    const fixture = TestBed.createComponent(LoteCadastro);
    const componente = fixture.componentInstance;

    componente.formulario.setValue({
      tipoTecido: TipoTecido.ALGODAO,
      pesoKg: 5,
      metragemAproximada: null,
      precoBaseKg: null,
      corPredominante: 'branco',
      descricao: '   ',
      localizacao: 'Recife',
    });
    componente.enviar();

    const pedido = httpMock.expectOne(URL_LOTES);
    expect(pedido.request.body.metragemAproximada).toBeUndefined();
    expect(pedido.request.body.precoBaseKg).toBeUndefined();
    expect(pedido.request.body.descricao).toBeUndefined();
    pedido.flush(resposta());
  });
});
