import { render, screen, within } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { describe, expect, test, vi } from 'vitest';

import { DatePicker } from './date-picker';

describe('DatePicker', () => {
  test('shows the value as dd/MM/yyyy', () => {
    render(<DatePicker id="expiry" value="2028-04-30" onChange={vi.fn()} />);

    expect(screen.getByRole('button', { name: /30\/04\/2028/ })).toBeVisible();
  });

  test('emits the picked day as an ISO date', async () => {
    const user = userEvent.setup();
    const onChange = vi.fn();
    render(<DatePicker id="expiry" value="2028-04-30" onChange={onChange} />);

    await user.click(screen.getByRole('button', { name: /30\/04\/2028/ }));
    await user.click(screen.getByRole('button', { name: /April 15th, 2028/ }));

    expect(onChange).toHaveBeenCalledWith('2028-04-15');
  });

  test('emits null when cleared', async () => {
    const user = userEvent.setup();
    const onChange = vi.fn();
    render(<DatePicker id="expiry" value="2028-04-30" onChange={onChange} />);

    await user.click(screen.getByRole('button', { name: /30\/04\/2028/ }));
    await user.click(screen.getByRole('button', { name: 'Clear' }));

    expect(onChange).toHaveBeenCalledWith(null);
  });

  test('starts the week on Monday', async () => {
    const user = userEvent.setup();
    render(<DatePicker id="expiry" value="2028-04-30" onChange={vi.fn()} />);

    await user.click(screen.getByRole('button', { name: /30\/04\/2028/ }));

    expect(
      within(screen.getAllByRole('gridcell')[0]).getByRole('button'),
    ).toHaveAccessibleName(/March 27th, 2028/);
  });

  test('jumps to another month and year through the dropdowns', async () => {
    const user = userEvent.setup();
    const onChange = vi.fn();
    render(<DatePicker id="expiry" value="2028-04-30" onChange={onChange} />);

    await user.click(screen.getByRole('button', { name: /30\/04\/2028/ }));
    await user.selectOptions(
      screen.getByRole('combobox', { name: /year/i }),
      '2032',
    );
    await user.selectOptions(
      screen.getByRole('combobox', { name: /month/i }),
      '2',
    );
    await user.click(screen.getByRole('button', { name: /March 10th, 2032/ }));

    expect(onChange).toHaveBeenCalledWith('2032-03-10');
  });
});
