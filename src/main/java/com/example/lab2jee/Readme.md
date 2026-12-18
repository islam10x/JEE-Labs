Opening Questions :
1. books and members should be application scoped, loans should be requestScoped.
2. two students accessing the same book at the same time to loan would be an issue if it was application scoped because it could affect the consistency of the data thats why we use concurrent hash map to let multiple users access the same book at the same time with request scope.