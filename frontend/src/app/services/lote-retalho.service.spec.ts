import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { environment } from '../../environments/environment';
import { LoteRetalhoService } from './lote-retalho.service';

describe('LoteRetalhoService — upload de fotos', () => {
  let service: LoteRetalhoService;
  let httpMock: HttpTestingController;

  beforeEach(() => {
    TestBed.configureTestingModule({
      providers: [provideHttpClient(), provideHttpClientTesting()],
    });
    service = TestBed.inject(LoteRetalhoService);
    httpMock = TestBed.inject(HttpTestingController);
  });

  afterEach(() => httpMock.verify());

  it('envia os arquivos como multipart/form-data sem fixar Content-Type manualmente', () => {
    const foto = new File([new Uint8Array([0x89, 0x50, 0x4e, 0x47])], 'amostra.png', {
      type: 'image/png',
    });
    let resposta: { urls: string[] } | undefined;

    service.enviarFotos(42, [foto]).subscribe((valor) => (resposta = valor));

    const pedido = httpMock.expectOne(`${environment.apiUrl}/lotes/42/fotos`);
    expect(pedido.request.method).toBe('POST');
    expect(pedido.request.body).toBeInstanceOf(FormData);
    expect((pedido.request.body as FormData).getAll('fotos')).toHaveLength(1);
    expect(pedido.request.headers.has('Content-Type')).toBe(false);

    pedido.flush({ urls: ['/api/uploads/00000000-0000-0000-0000-000000000001.png'] });
    expect(resposta?.urls).toHaveLength(1);
  });
});
