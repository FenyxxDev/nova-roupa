import { Component, inject } from '@angular/core';
import { ActivatedRoute, RouterLink } from '@angular/router';

@Component({
  selector: 'app-legal',
  imports: [RouterLink],
  templateUrl: './legal.html',
  styleUrl: './legal.css',
})
export class Legal {
  private readonly route = inject(ActivatedRoute);
  readonly tipo: 'termos' | 'privacidade' =
    this.route.snapshot.data['tipo'] === 'privacidade' ? 'privacidade' : 'termos';
}
