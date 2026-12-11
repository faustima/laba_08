package by.bseu.pp.lab08;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.List;


public final class StockTransferService {
    private final ConnectionProvider provider;
    private final WarehouseRepository warehouses;
    private final MovementRepository movements;

    public StockTransferService(ConnectionProvider provider, WarehouseRepository warehouses, MovementRepository movements) {
        if (provider == null || warehouses == null || movements == null)
            throw new IllegalArgumentException("Зависимости не заданы");
        this.provider = provider;
        this.warehouses = warehouses;
        this.movements = movements;
    }

    void validateTransfer(Warehouse source, Warehouse target, int quantity) {
        // 1. Разные склады
        if (source.getId() == target.getId()) {
            throw new BusinessException("Source and target warehouses must be different");
        }

        // 2. Достаточный остаток источника
        if (source.getQuantity() < quantity) {
            throw new BusinessException("Insufficient stock at source warehouse");
        }

        // 3. Результат назначения не больше int MAX (приведение к long ДО сложения!)
        if ((long) target.getQuantity() + quantity > Integer.MAX_VALUE) {
            throw new BusinessException("Target warehouse quantity would overflow Integer.MAX_VALUE");
        }
    }


    public Movement transfer(long sourceId, long targetId, int quantity, String operationCode) throws SQLException {
        Checks.transfer(sourceId, targetId, quantity, operationCode);

        // Открываем одно соединение на всю операцию
        try (Connection connection = provider.openConnection()) {
            connection.setAutoCommit(false); // Начинаем транзакцию

            try {
                // Ищем склады (используем поля warehouses, а не warehouseRepository)
                Warehouse source = warehouses.findById(connection, sourceId)
                        .orElseThrow(() -> new BusinessException("Source warehouse not found: " + sourceId));

                Warehouse target = warehouses.findById(connection, targetId)
                        .orElseThrow(() -> new BusinessException("Target warehouse not found: " + targetId));

                // Валидация правил
                validateTransfer(source, target, quantity);

                // Списание
                if (!warehouses.decrease(connection, sourceId, quantity)) {
                    throw new BusinessException("Failed to decrease source stock");
                }

                // Зачисление
                if (!warehouses.increase(connection, targetId, quantity)) {
                    throw new BusinessException("Failed to increase target stock");
                }

                Movement savedMovement = movements.insert(connection,operationCode,sourceId, targetId, quantity);

                // Фиксируем транзакцию
                connection.commit();
                return savedMovement;

            } catch (SQLException | RuntimeException ex) {
                // Откат при любой ошибке
                try {
                    connection.rollback();
                } catch (SQLException rollbackError) {
                    ex.addSuppressed(rollbackError); // Сохраняем ошибку отката
                }
                throw ex; // Пробрасываем исходную ошибку дальше
            }
        }
    }


    public List<Warehouse> getWarehouses() throws SQLException {
        try(Connection connection=provider.openConnection()){return warehouses.findAll(connection);}
    }

    public List<Movement> getMovements() throws SQLException {
        try(Connection connection=provider.openConnection()){return movements.findAll(connection);}
    }
}