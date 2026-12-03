import { NgModule } from '@angular/core';
import { RouterModule, Routes } from '@angular/router';
import { DashboardComponent } from './components/dashboard/dashboard.component';
import { PolicyEngineComponent } from './components/policy-engine/policy-engine.component';
import { ElasticsearchComponent } from './components/elastic-search/elastic-search.component';

const routes: Routes = [
  { path: '', component: DashboardComponent },
  { path: 'policy-engine', component: PolicyEngineComponent },
  {path : 'elastic-search', component : ElasticsearchComponent},
  { path: '**', redirectTo: '' }  // Fallback route
];

@NgModule({
  imports: [RouterModule.forRoot(routes)],
  exports: [RouterModule]
})
export class AppRoutingModule { }
