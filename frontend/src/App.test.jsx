import { describe,it,expect } from 'vitest';
import { render,screen } from '@testing-library/react';
import App from './App.jsx';

describe('dashboard initial state',()=>{it('shows loading and selector',()=>{render(<App/>);expect(screen.getByText(/Connecting to market data/)).toBeTruthy();expect(screen.getByLabelText('Index')).toBeTruthy();});});
